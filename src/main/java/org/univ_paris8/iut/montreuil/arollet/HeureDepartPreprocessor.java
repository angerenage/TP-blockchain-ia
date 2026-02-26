package org.univ_paris8.iut.montreuil.arollet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class HeureDepartPreprocessor {
	public static void convertPreprocessor(Path inputPath, Path outputPath) {
		try {
			List<String> lines = Files.readAllLines(inputPath);
			if (lines.isEmpty()) {
				throw new IOException("Le fichier source est vide");
			}

			String header = lines.get(0);
			String[] columns = header.split(",", -1);
			int heureIndex = -1;
			for (int i = 0; i < columns.length; i++) {
				if ("heure_depart".equals(columns[i])) {
					heureIndex = i;
					break;
				}
			}
			if (heureIndex < 0) {
				throw new IOException("Colonne heure_depart introuvable");
			}

			List<String> converted = new ArrayList<>();
			converted.add(header + ",heure_decimal");
			for (int i = 1; i < lines.size(); i++) {
				String line = lines.get(i);
				if (line.isBlank()) {
					continue;
				}
				String[] parts = line.split(",", -1);
				if (parts.length <= heureIndex) {
					throw new IOException("Ligne CSV invalide: " + line);
				}
				double decimalHour = parseHourToDecimal(parts[heureIndex]);
				converted.add(line + "," + decimalHour);
			}

			Files.write(outputPath, converted);
		} catch (IOException e) {
			throw new RuntimeException("Erreur de conversion du fichier CSV", e);
		}
	}

	private static double parseHourToDecimal(String hhmm) throws IOException {
		String[] timeParts = hhmm.split(":", -1);
		if (timeParts.length != 2) {
			throw new IOException("Format d'heure invalide: " + hhmm);
		}
		try {
			int hours = Integer.parseInt(timeParts[0].trim());
			int minutes = Integer.parseInt(timeParts[1].trim());
			return hours + (minutes / 60.0);
		} catch (NumberFormatException e) {
			throw new IOException("Format d'heure invalide: " + hhmm, e);
		}
	}
}
