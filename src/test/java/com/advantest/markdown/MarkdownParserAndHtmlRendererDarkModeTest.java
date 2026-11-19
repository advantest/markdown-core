/*
 * Copyright © 2026 Advantest Europe GmbH
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.advantest.markdown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

import com.advantest.resources.UnresolvedResource;

/**
 * Tests rendering PlantUML diagrams in dark mode, see
 * {@link MarkdownParserAndHtmlRenderer#parseMarkdownAndRenderHtml(String, com.advantest.resources.Resource, boolean)}.
 */
class MarkdownParserAndHtmlRendererDarkModeTest {

	private static final String MARKDOWN = "# Title\n\n```plantuml\n@startuml\nAlice -> Bob: Hello\n@enduml\n```\n";

	private static final String DARK_BACKGROUND = "background: #1B1B1B;";
	private static final String LIGHT_BACKGROUND = "background: #FFFFFF;";

	private final MarkdownParserAndHtmlRenderer parserAndRenderer = new MarkdownParserAndHtmlRenderer();

	@Test
	void aDiagramIsDrawnOnADarkBackgroundInDarkMode() {
		String html = this.parserAndRenderer.parseMarkdownAndRenderHtml(MARKDOWN,
				UnresolvedResource.UNKNOWN_DOCUMENT, true);

		assertTrue(html.contains(DARK_BACKGROUND));
		assertFalse(html.contains(LIGHT_BACKGROUND));
	}

	@Test
	void aDiagramIsDrawnOnALightBackgroundOutsideDarkMode() {
		String html = this.parserAndRenderer.parseMarkdownAndRenderHtml(MARKDOWN,
				UnresolvedResource.UNKNOWN_DOCUMENT, false);

		assertTrue(html.contains(LIGHT_BACKGROUND));
		assertFalse(html.contains(DARK_BACKGROUND));
		assertEquals(this.parserAndRenderer.parseMarkdownAndRenderHtml(MARKDOWN,
				UnresolvedResource.UNKNOWN_DOCUMENT), html);
	}

	@Test
	void rejectsAMissingResource() {
		assertThrows(IllegalArgumentException.class,
				() -> this.parserAndRenderer.parseMarkdownAndRenderHtml(MARKDOWN, null, true));
	}

	@Test
	void oneRendererServesLightAndDarkRendersConcurrently() throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(4);
		try {
			List<Future<String>> results = new ArrayList<>();
			for (int i = 0; i < 8; i++) {
				boolean dark = i % 2 == 0;
				results.add(executor.submit(() -> this.parserAndRenderer.parseMarkdownAndRenderHtml(MARKDOWN,
						UnresolvedResource.UNKNOWN_DOCUMENT, dark)));
			}
			for (int i = 0; i < results.size(); i++) {
				String html = results.get(i).get();
				boolean dark = i % 2 == 0;
				assertTrue(html.contains(dark ? DARK_BACKGROUND : LIGHT_BACKGROUND), "render " + i);
				assertFalse(html.contains(dark ? LIGHT_BACKGROUND : DARK_BACKGROUND), "render " + i);
			}
		} finally {
			executor.shutdownNow();
		}
	}

}
