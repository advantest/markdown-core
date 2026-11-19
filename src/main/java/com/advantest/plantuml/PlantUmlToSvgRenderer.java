/*
 * Copyright © 2022-2026 Advantest Europe GmbH
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.advantest.plantuml;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.advantest.flexmark.ext.plantuml.PlantUmlExtension;

import net.sourceforge.plantuml.FileFormat;
import net.sourceforge.plantuml.FileFormatOption;
import net.sourceforge.plantuml.GeneratedImage;
import net.sourceforge.plantuml.SourceFileReader;
import net.sourceforge.plantuml.SourceStringReader;
import net.sourceforge.plantuml.preproc.Defines;

public class PlantUmlToSvgRenderer {
	
	private static final Logger LOG = LoggerFactory.getLogger(PlantUmlToSvgRenderer.class);
	
	public String plantUmlToSvg(String plantUmlCode) {
		PlantUmlExtension.disableTimeBasedErrorDecorations();
		String value;
		try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
			SourceStringReader reader = new SourceStringReader(plantUmlCode);
			reader.outputImage(os, new FileFormatOption(FileFormat.SVG));
			value = new String(os.toByteArray(), StandardCharsets.UTF_8);
		} catch (Exception e) {
			throw new RuntimeException("PlantUML exception on given PlantUML source code:\n" + plantUmlCode, e);
		}

		return value;
	}
	
	public File plantUmlToSvg(File plantUmlSourceFile, File targetDirectory) {
		if (plantUmlSourceFile == null || !plantUmlSourceFile.canRead()) {
			throw new IllegalArgumentException(String.format("Cannot read PlantUML source file %s", plantUmlSourceFile));
		}
		
		File targetDir = targetDirectory == null ? plantUmlSourceFile.getParentFile() : targetDirectory;
		File targetFile = null;
		SourceFileReader reader;
		PlantUmlExtension.disableTimeBasedErrorDecorations();
		try {
			reader = new SourceFileReader(true, Defines.createWithFileName(plantUmlSourceFile),
					plantUmlSourceFile, targetDir, Collections.<String>emptyList(), StandardCharsets.UTF_8.name(), new FileFormatOption(FileFormat.SVG));
			reader.setCheckMetadata(true);
			List<GeneratedImage> list = reader.getGeneratedImages();
			
			if (!list.isEmpty()) {
				GeneratedImage img = list.get(0);
				// the interface names every image it hands out a PNG file, whatever format it was drawn in
				targetFile = img.getPngFile();
			} else {
				LOG.warn("No diagram was drawn from file {}. It holds no diagram PlantUML recognises,"
						+ " i.e. no block between @startuml and @enduml.", plantUmlSourceFile.getAbsolutePath());
			}
		} catch (Exception e) {
			throw new RuntimeException(
					String.format("PlantUML exception on PlantUML source code file %s", plantUmlSourceFile.getAbsolutePath()), e);
		}
		
		return targetFile;
	}

	public File plantUmlToSvg(File pumlSourceFile) {
		return plantUmlToSvg(pumlSourceFile, null);
	}
	
}
