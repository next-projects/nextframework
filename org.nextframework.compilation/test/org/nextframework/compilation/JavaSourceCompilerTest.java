package org.nextframework.compilation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;

import org.junit.Test;

public class JavaSourceCompilerTest {

	@Test
	public void laterCompilationCanUseAClassGeneratedByTheSameClassLoader() throws Exception {
		try (URLClassLoader parent = new URLClassLoader(new URL[0], getClass().getClassLoader())) {
			Class<?> base = compile(parent, "generated.dependency.GeneratedBase",
					"package generated.dependency; public class GeneratedBase { public String value() { return \"base\"; } }");
			Class<?> child = compile(parent, "generated.dependency.GeneratedChild",
					"package generated.dependency; public class GeneratedChild extends GeneratedBase { }");

			assertSame(base.getClassLoader(), child.getClassLoader());
			assertEquals("base", child.getMethod("value").invoke(child.getDeclaredConstructor().newInstance()));
		}
	}

	@Test
	public void childClassLoaderCompilationCanUseAClassGeneratedByItsParent() throws Exception {
		try (URLClassLoader applicationLoader = new URLClassLoader(new URL[0], getClass().getClassLoader())) {
			Class<?> extendedBean = compile(applicationLoader, "generated.parent.ExtendedBean",
					"package generated.parent; public class ExtendedBean { }");
			try (URLClassLoader reportLoader = new URLClassLoader(new URL[0], extendedBean.getClassLoader())) {
				Class<?> report = compile(reportLoader, "generated.parent.report.GeneratedReport",
						"package generated.parent.report; import generated.parent.ExtendedBean; "
								+ "public class GeneratedReport { public Class<?> rowType() { return ExtendedBean.class; } }");

				Object reportInstance = report.getDeclaredConstructor().newInstance();
				assertSame(extendedBean, report.getMethod("rowType").invoke(reportInstance));
			}
		}
	}

	@Test
	public void generatedBytecodeIsIsolatedByParentClassLoader() throws Exception {
		try (URLClassLoader firstParent = new URLClassLoader(new URL[0], getClass().getClassLoader());
				URLClassLoader secondParent = new URLClassLoader(new URL[0], getClass().getClassLoader())) {
			compile(firstParent, "generated.isolation.FirstOnly",
					"package generated.isolation; public class FirstOnly { }");

			RuntimeException error = assertThrows(RuntimeException.class,
					() -> compile(secondParent, "generated.isolation.InvalidConsumer",
							"package generated.isolation; public class InvalidConsumer extends FirstOnly { }"));

			assertTrue(error.getMessage().contains("FirstOnly"));
		}
	}

	private Class<?> compile(ClassLoader classLoader, String className, String source) throws Exception {
		return JavaSourceCompiler.compileClass(classLoader, className, source.getBytes(StandardCharsets.UTF_8));
	}
}
