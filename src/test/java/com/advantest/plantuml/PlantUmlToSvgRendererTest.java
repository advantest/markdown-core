/*
 * Copyright © 2026 Advantest Europe GmbH
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.advantest.plantuml;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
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
 * Tests for {@link PlantUmlToSvgRenderer}, which draws diagrams of a kind that needs no Graphviz,
 * so that they can be drawn on every machine.
 */
class PlantUmlToSvgRendererTest {

	private static final String SEQUENCE_DIAGRAM = "@startuml\nAlice -> Bob: Hello Bob\n@enduml\n";

	private static final String ERRONEOUS_DIAGRAM = "@startuml\nclass ArrayList {\n@enduml\n";

	@TempDir
	private Path tempDir;

	private final PlantUmlToSvgRenderer renderer = new PlantUmlToSvgRenderer();

	@BeforeEach
	void letPlantUmlDecorateErrorDiagramsAgain() throws ReflectiveOperationException {
		decorationsDisabledFlag().setBoolean(null, false);
	}

	@Test
	void drawsDiagramCodeAsSvgContainingTheNamesInTheDiagram() {
		String svg = this.renderer.plantUmlToSvg(SEQUENCE_DIAGRAM);

		assertTrue(svg.contains("<svg"));
		assertTrue(svg.contains("Alice"));
		assertTrue(svg.contains("Bob"));
		assertTrue(svg.contains("Hello Bob"));
	}

	@Test
	void drawsTheSameDiagramTheSameWayEveryTime() {
		assertEquals(this.renderer.plantUmlToSvg(SEQUENCE_DIAGRAM), this.renderer.plantUmlToSvg(SEQUENCE_DIAGRAM));
	}

	@Test
	void reportsDiagramCodeThatIsNullAsAFailure() {
		RuntimeException failure = assertThrows(RuntimeException.class, () -> this.renderer.plantUmlToSvg((String) null));

		assertNotNull(failure.getCause());
	}

	@Test
	void writesTheSvgOfADiagramFileNextToTheFileByDefault() throws IOException {
		File source = writeDiagramFile("sequence.puml");

		File svgFile = this.renderer.plantUmlToSvg(source);

		assertNotNull(svgFile);
		assertEquals(source.getParentFile(), svgFile.getParentFile());
		assertTrue(svgFile.getName().endsWith(".svg"));
		assertTrue(Files.readString(svgFile.toPath()).contains("Hello Bob"));
	}

	@Test
	void writesTheSvgOfADiagramFileIntoTheDirectoryItIsGiven() throws IOException {
		File source = writeDiagramFile("sequence.puml");
		File targetDirectory = Files.createDirectories(this.tempDir.resolve("out")).toFile();

		File svgFile = this.renderer.plantUmlToSvg(source, targetDirectory);

		assertNotNull(svgFile);
		assertEquals(targetDirectory, svgFile.getParentFile());
		assertTrue(Files.readString(svgFile.toPath()).contains("Hello Bob"));
	}

	@Test
	void answersNothingForAFileHoldingNoDiagram() throws IOException {
		File source = this.tempDir.resolve("empty.puml").toFile();
		Files.writeString(source.toPath(), "no diagram in here\n");

		assertNull(this.renderer.plantUmlToSvg(source));
	}

	@Test
	void warnsAboutAFileHoldingNoDiagram() throws IOException {
		File source = this.tempDir.resolve("empty.puml").toFile();
		Files.writeString(source.toPath(), "no diagram in here\n");

		String written = whatIsLoggedWhile(() -> this.renderer.plantUmlToSvg(source));

		assertTrue(written.contains("WARN"));
		assertTrue(written.contains(source.getAbsolutePath()));
		assertTrue(written.contains("@startuml"));
	}

	@Test
	void refusesADiagramFileThatCannotBeRead() {
		File missingFile = this.tempDir.resolve("missing.puml").toFile();

		IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
				() -> this.renderer.plantUmlToSvg(missingFile));

		assertTrue(failure.getMessage().contains(missingFile.toString()));
		assertThrows(IllegalArgumentException.class, () -> this.renderer.plantUmlToSvg((File) null));
	}

	/**
	 * PlantUML adds donation requests to its error diagrams depending on the minute they are drawn in.
	 * The renderer must switch them off, so that the same erroneous diagram renders the same way every time.
	 */
	@Test
	void anErroneousDiagramRendersWithoutTimeBasedDecorations() throws ReflectiveOperationException {
		String svg = this.renderer.plantUmlToSvg(ERRONEOUS_DIAGRAM);

		assertTrue(decorationsDisabledFlag().getBoolean(null));
		assertErrorDiagramWithoutDecorations(svg);
		assertEquals(svg, this.renderer.plantUmlToSvg(ERRONEOUS_DIAGRAM));
	}

	@Test
	void anErroneousDiagramFileRendersWithoutTimeBasedDecorations() throws IOException, ReflectiveOperationException {
		Path source = Files.writeString(this.tempDir.resolve("erroneous.puml"), ERRONEOUS_DIAGRAM);

		File svgFile = this.renderer.plantUmlToSvg(source.toFile());

		assertTrue(decorationsDisabledFlag().getBoolean(null));
		assertErrorDiagramWithoutDecorations(Files.readString(svgFile.toPath(), StandardCharsets.UTF_8));
	}

	private File writeDiagramFile(String name) throws IOException {
		Path source = this.tempDir.resolve(name);
		Files.writeString(source, SEQUENCE_DIAGRAM);
		return source.toFile();
	}

	/**
	 * Answers what the logging binding of the test run writes while the given work is done. The
	 * binding writes to the error stream of the process, so that stream is the only place a test can
	 * read a log entry from.
	 */
	private String whatIsLoggedWhile(Runnable work) {
		PrintStream errorStreamBefore = System.err;
		ByteArrayOutputStream written = new ByteArrayOutputStream();
		try (PrintStream collecting = new PrintStream(written, true, StandardCharsets.UTF_8)) {
			System.setErr(collecting);
			work.run();
		} finally {
			System.setErr(errorStreamBefore);
		}
		return written.toString(StandardCharsets.UTF_8);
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
