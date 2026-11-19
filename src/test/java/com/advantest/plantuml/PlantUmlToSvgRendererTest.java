/*
 * Copyright © 2026 Advantest Europe GmbH
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.advantest.plantuml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import net.sourceforge.plantuml.error.PSystemError;

/**
 * PlantUML adds donation requests to its error diagrams depending on the minute they are drawn in. The renderer
 * must switch them off, so that the same erroneous diagram renders the same way every time.
 */
class PlantUmlToSvgRendererTest {

	private static final String ERRONEOUS_DIAGRAM = "@startuml\nclass ArrayList {\n@enduml\n";

	private final PlantUmlToSvgRenderer renderer = new PlantUmlToSvgRenderer();

	@BeforeEach
	void letPlantUmlDecorateErrorDiagramsAgain() throws ReflectiveOperationException {
		decorationsDisabledFlag().setBoolean(null, false);
	}

	@Test
	void anErroneousDiagramRendersWithoutTimeBasedDecorations() throws ReflectiveOperationException {
		String svg = renderer.plantUmlToSvg(ERRONEOUS_DIAGRAM);

		assertTrue(decorationsDisabledFlag().getBoolean(null));
		assertErrorDiagramWithoutDecorations(svg);
		assertEquals(svg, renderer.plantUmlToSvg(ERRONEOUS_DIAGRAM));
	}

	@Test
	void anErroneousDiagramFileRendersWithoutTimeBasedDecorations(@TempDir Path directory)
			throws IOException, ReflectiveOperationException {
		Path source = Files.writeString(directory.resolve("erroneous.puml"), ERRONEOUS_DIAGRAM);

		File svgFile = renderer.plantUmlToSvg(source.toFile());

		assertTrue(decorationsDisabledFlag().getBoolean(null));
		assertErrorDiagramWithoutDecorations(Files.readString(svgFile.toPath(), StandardCharsets.UTF_8));
	}

	private static void assertErrorDiagramWithoutDecorations(String svg) {
		String lowerCase = svg.toLowerCase(Locale.ROOT);
		assertTrue(svg.contains("<svg"), svg);
		assertTrue(svg.contains("Syntax Error"), svg);
		assertFalse(lowerCase.contains("patreon"), svg);
		assertFalse(lowerCase.contains("liberapay"), svg);
	}

	private static Field decorationsDisabledFlag() throws NoSuchFieldException {
		Field flag = PSystemError.class.getDeclaredField("disableTimeBasedErrorDecorations");
		flag.setAccessible(true);
		return flag;
	}
}
