/*
 * Copyright © 2022-2026 Advantest Europe GmbH
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.advantest.markdown;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.advantest.flexmark.ext.plantuml.PlantUmlExtension;
import com.vladsch.flexmark.util.ast.Document;

import static org.junit.jupiter.api.Assertions.*;


class MarkdownParserAndHtmlRendererBasicTest {
	
	private MarkdownParserAndHtmlRenderer parserRenderer;
	
	@BeforeEach
	void setUp() {
		parserRenderer = new MarkdownParserAndHtmlRenderer();
	}
	
	@AfterEach
	void tearDown() {
		parserRenderer = null;
	}
	
	@ParameterizedTest
	@CsvSource({
		"fileName.md, md",
		"otherFile.puml, puml",
		"/usr/local/something/file.x, x",
		"someDirectory, ",
		"some/path/to/directory, ",
		"some/path/file., "
	})
	void readingFileExtensionWorks(String filePath, String fileExtension) {
		File file = new File(filePath);
		
		String returnedFileExtension = parserRenderer.getFileExtension(file);
		
		assertEquals(fileExtension, returnedFileExtension);
	}
	
	@Test
	void readingTextFileWorks() throws Exception {
		String filePath = "src/test/resources/PlantUML/testGraphviz.puml";
		File file = new File(filePath);
		
		String fileContents = parserRenderer.readTextFromFile(file);
		
		String expected = "@startuml\ntestdot\n@enduml";
		assertEquals(expected, fileContents);
	}
	
	@Test
	void readingNonExistentFileThrowsException() {
		String filePath = "src/test/resources/nonExistentFile.foo";
		File file = new File(filePath);
		
		assertThrows(IOException.class,
				() -> parserRenderer.readTextFromFile(file));
	}
	
	@Test
	void readingTheFileExtensionOfNoFileAnswersNothing() {
		assertNull(parserRenderer.getFileExtension(null));
	}
	
	@Test
	void parsingAndRenderingSourceCodeAnswersItsHtml() {
		String html = parserRenderer.parseMarkdownAndRenderHtml("# Title\n\nSome *emphasized* text.\n");
		
		assertTrue(html.contains("<h1>Title</h1>"), html);
		assertTrue(html.contains("<em>emphasized</em>"), html);
	}
	
	@Test
	void parsingAFileRemembersItsPath(@TempDir Path directory) throws IOException {
		File markdownFile = Files.writeString(directory.resolve("document.md"), "# Title\n").toFile();
		
		Document document = parserRenderer.parseMarkdown(markdownFile);
		
		assertEquals(markdownFile.getAbsolutePath(), PlantUmlExtension.KEY_DOCUMENT_FILE_PATH.get(document));
	}
	
	@Test
	void refusesToParseNoFile() {
		assertThrows(IllegalArgumentException.class, () -> parserRenderer.parseMarkdown((File) null));
	}
	
	@Test
	void refusesToParseAFileThatCannotBeRead(@TempDir Path directory) {
		File missingFile = directory.resolve("missing.md").toFile();
		
		assertThrows(IllegalArgumentException.class, () -> parserRenderer.parseMarkdown(missingFile));
	}
	
	@Test
	void refusesToParseAFileThatIsNotNamedLikeAMarkdownFile(@TempDir Path directory) throws IOException {
		File textFile = Files.writeString(directory.resolve("document.txt"), "# Title\n").toFile();
		
		assertThrows(IllegalArgumentException.class, () -> parserRenderer.parseMarkdown(textFile));
	}
	
}
