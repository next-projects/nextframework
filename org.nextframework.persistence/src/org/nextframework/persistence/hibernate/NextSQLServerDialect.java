package org.nextframework.persistence.hibernate;

import org.hibernate.JDBCException;
import org.hibernate.boot.model.FunctionContributions;
import org.hibernate.boot.model.TypeContributions;
import org.hibernate.community.dialect.SQLServerLegacyDialect;
import org.hibernate.dialect.function.StandardSQLFunction;
import org.hibernate.exception.spi.SQLExceptionConversionDelegate;
import org.hibernate.query.sqm.function.SqmFunctionRegistry;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.StandardBasicTypes;
import org.hibernate.type.descriptor.sql.internal.DdlTypeImpl;

public class NextSQLServerDialect extends SQLServerLegacyDialect {

	public NextSQLServerDialect() {
		super();
	}

	@Override
	public SQLExceptionConversionDelegate buildSQLExceptionConversionDelegate() {
		SQLExceptionConversionDelegate custom = new NextSQLServerExceptionConversionDelegate();
		SQLExceptionConversionDelegate standard = super.buildSQLExceptionConversionDelegate();
		return (exception, message, sql) -> {
			JDBCException translated = custom.convert(exception, message, sql);
			if (translated == null && standard != null) {
				translated = standard.convert(exception, message, sql);
			}
			return translated;
		};
	}

	@Override
	protected void registerColumnTypes(TypeContributions typeContributions, ServiceRegistry serviceRegistry) {
		super.registerColumnTypes(typeContributions, serviceRegistry);
		typeContributions.getTypeConfiguration()
				.getDdlTypeRegistry()
				.addDescriptor(new DdlTypeImpl(SqlTypes.INTEGER, "INTEGER", this));
	}

	@Override
	public void initializeFunctionRegistry(FunctionContributions functionContributions) {
		super.initializeFunctionRegistry(functionContributions);
		SqmFunctionRegistry registry = functionContributions.getFunctionRegistry();
		registry.register("datediff", new StandardSQLFunction("datediff", StandardBasicTypes.INTEGER));
	}

}
