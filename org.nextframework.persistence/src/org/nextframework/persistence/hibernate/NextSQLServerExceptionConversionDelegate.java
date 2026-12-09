package org.nextframework.persistence.hibernate;

import java.sql.SQLException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.JDBCException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.hibernate.exception.spi.SQLExceptionConversionDelegate;
import org.nextframework.bean.BeanDescriptorFactory;
import org.nextframework.bean.PropertyDescriptor;
import org.nextframework.classmanager.ClassManagerFactory;
import org.nextframework.service.ServiceException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/** Interprets SQL Server integrity errors without opening another DB connection. */
public class NextSQLServerExceptionConversionDelegate implements SQLExceptionConversionDelegate {

	private static final Pattern SQL_TABLE = Pattern.compile(
			"(?is)^\\s*(?:delete\\s+(?:from\\s+)?|insert\\s+(?:into\\s+)?|update\\s+)([\\w\\[\\]\\\".]+)");
	private static final Pattern MESSAGE_TABLE = Pattern.compile(
			"(?i)(?:table|object|tabela|objeto)\\s+[\"']([^\"']+)[\"']");
	private static final Pattern MESSAGE_COLUMN = Pattern.compile(
			"(?i)(?:column|coluna)\\s+[\"']([^\"']+)[\"']");
	private static final Pattern MESSAGE_CONSTRAINT = Pattern.compile(
			"(?i)(?:constraint|index|restri[çc][ãa]o|[íi]ndice)\\s+[\"']([^\"']+)[\"']");

	@Override
	public JDBCException convert(SQLException exception, String message, String sql) {

		String statement = sql != null ? sql.replaceFirst("(?s)^\\s*(?:/\\*.*?\\*/\\s*)*", "") : "";
		String sqlTable = extract(SQL_TABLE, statement);
		boolean delete = statement.toLowerCase(Locale.ROOT).startsWith("delete");

		Set<SQLException> visited = Collections.newSetFromMap(new IdentityHashMap<SQLException, Boolean>());

		for (SQLException error = exception; error != null && visited.add(error); error = error.getNextException()) {

			String code;
			Object[] arguments;
			ConstraintKind kind = ConstraintKind.OTHER;
			String detail = error.getMessage() != null ? error.getMessage() : "";
			String table = extract(MESSAGE_TABLE, detail);

			switch (error.getErrorCode()) {
				case 547:
					String upper = detail.toUpperCase(Locale.ROOT);
					if (upper.contains("REFERENCE") || upper.contains("FOREIGN KEY")) {
						kind = ConstraintKind.FOREIGN_KEY;
						code = delete ? "persistence.delete.referenced" : "persistence.reference.invalid";
						arguments = new Object[] { entityLabel(sqlTable), entityLabel(table) };
					} else {
						kind = upper.contains("CHECK") ? ConstraintKind.CHECK : ConstraintKind.OTHER;
						code = "persistence.integrity";
						arguments = new Object[0];
					}
					break;
				case 515:
					kind = ConstraintKind.NOT_NULL;
					code = delete ? "persistence.delete.requiredReference" : "persistence.required";
					arguments = delete
							? new Object[] { entityLabel(sqlTable), entityLabel(table) }
							: new Object[] { propertyLabel(table, extract(MESSAGE_COLUMN, detail)) };
					break;
				case 2601:
				case 2627:
					code = "persistence.duplicate";
					arguments = new Object[0];
					kind = ConstraintKind.UNIQUE;
					break;
				default:
					continue;
			}

			return new UserMessageConstraintViolationException(message, exception, sql, kind, extract(MESSAGE_CONSTRAINT, detail), code, arguments);
		}

		return null;
	}

	private static String extract(Pattern pattern, String value) {
		Matcher matcher = pattern.matcher(value != null ? value : "");
		return matcher.find() ? matcher.group(1) : null;
	}

	private static String simpleName(String name) {
		if (name == null) {
			return "";
		}
		String unquoted = name.replace("[", "").replace("]", "").replace("\"", "");
		return unquoted.substring(unquoted.lastIndexOf('.') + 1);
	}

	protected Class<?>[] getEntityClasses() {
		return ClassManagerFactory.getClassManager().getClassesWithAnnotation(Entity.class);
	}

	private Class<?> entityClass(String tableName) {
		String name = simpleName(tableName);
		if (name.isEmpty()) {
			return null;
		}
		try {
			for (Class<?> entity : getEntityClasses()) {
				Table table = entity.getAnnotation(Table.class);
				String mapped = table != null && !table.name().isEmpty() ? table.name() : entity.getSimpleName();
				if (simpleName(mapped).equalsIgnoreCase(name)) {
					return entity;
				}
			}
		} catch (ServiceException e) {
			// Infrastructure may be unavailable during startup. Use a generic label.
		}
		return null;
	}

	private MessageSourceResolvable entityLabel(String tableName) {
		Class<?> entity = entityClass(tableName);
		return entity != null
				? new DefaultMessageSourceResolvable(new String[] { entity.getName() }, null, entity.getSimpleName())
				: new DefaultMessageSourceResolvable("persistence.record");
	}

	private MessageSourceResolvable propertyLabel(String tableName, String columnName) {
		Class<?> entity = entityClass(tableName);
		if (entity != null && columnName != null) {
			for (PropertyDescriptor property : BeanDescriptorFactory.forClass(entity).getPropertyDescriptors()) {
				Column column = property.getAnnotation(Column.class);
				JoinColumn join = property.getAnnotation(JoinColumn.class);
				String mapped = column != null && !column.name().isEmpty() ? column.name()
						: join != null && !join.name().isEmpty() ? join.name() : property.getName();
				if (mapped.equalsIgnoreCase(columnName)) {
					return new DefaultMessageSourceResolvable(new String[] { entity.getName() + "." + property.getName() },
							null, property.getName());
				}
			}
		}
		return new DefaultMessageSourceResolvable("persistence.requiredField");
	}

}
