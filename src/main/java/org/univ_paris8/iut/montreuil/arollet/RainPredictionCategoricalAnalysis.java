package org.univ_paris8.iut.montreuil.arollet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.tribuo.Example;
import org.tribuo.Feature;
import org.tribuo.Model;
import org.tribuo.MutableDataset;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;
import org.tribuo.classification.LabelFactory;
import org.tribuo.classification.sgd.linear.LogisticRegressionTrainer;
import org.tribuo.data.columnar.FieldProcessor;
import org.tribuo.data.columnar.RowProcessor;
import org.tribuo.data.columnar.processors.field.IdentityProcessor;
import org.tribuo.data.columnar.processors.response.FieldResponseProcessor;
import org.tribuo.data.csv.CSVDataSource;
import org.tribuo.evaluation.TrainTestSplitter;
import org.tribuo.impl.ArrayExample;

public class RainPredictionCategoricalAnalysis {
	private static final Path INPUT_DATASET = Paths.get("src", "main", "resources", "livraison_retards_dataset.csv");
	private static final Path NORMALIZED_DATASET = Paths.get("target", "rain-analysis", "livraison_retards_dataset_normalized.csv");
	private static final LabelFactory LABEL_FACTORY = new LabelFactory();

	public record BinaryMetrics(
		int total,
		int trueOuiPredOui,
		int trueOuiPredNon,
		int trueNonPredOui,
		int trueNonPredNon,
		double accuracy,
		double f1Oui,
		double f1Non
	) {}

	public record ProbabilityTreeResult(
		int totalRows,
		int countRetardOui,
		int countVendrediEtRetardOui,
		int countVendrediRetardOuiPluieOui,
		int countVendrediRetardOuiPluieNon,
		double pRetardOui,
		double pVendrediGivenRetardOui,
		double pPluieOuiGivenVendrediRetardOui,
		double pPluieNonGivenVendrediRetardOui,
		double pPathPluieOui,
		double pPathPluieNon
	) {}

	public record AnalysisResult(
		Path normalizedDatasetPath,
		Model<Label> model,
		BinaryMetrics metrics,
		ProbabilityTreeResult probabilityTree,
		Prediction<Label> prediction
	) {}

	private static RowProcessor<Label> buildRowProcessor() {
		LinkedHashMap<String, FieldProcessor> fieldProcessors = new LinkedHashMap<>();
		fieldProcessors.put("jour_semaine", new IdentityProcessor("jour_semaine"));
		fieldProcessors.put("retard", new IdentityProcessor("retard"));

		FieldResponseProcessor<Label> responseProcessor = new FieldResponseProcessor<>("pluie", "Non", LABEL_FACTORY);
		return new RowProcessor<>(responseProcessor, fieldProcessors);
	}

	public static Path normalizeCategoricalValues(Path inputPath, Path outputPath) throws IOException {
		List<String> lines = Files.readAllLines(inputPath, StandardCharsets.UTF_8);
		if (lines.isEmpty()) {
			throw new IOException("Le fichier source est vide");
		}

		String[] header = lines.get(0).split(",", -1);
		int pluieIndex = indexOf(header, "pluie");
		int jourIndex = indexOf(header, "jour_semaine");
		int retardIndex = indexOf(header, "retard");
		if (pluieIndex < 0 || jourIndex < 0 || retardIndex < 0) {
			throw new IOException("Colonnes attendues introuvables (pluie, jour_semaine, retard)");
		}

		List<String> normalized = new ArrayList<>();
		normalized.add(lines.get(0));
		for (int i = 1; i < lines.size(); i++) {
			String line = lines.get(i);
			if (line.isBlank()) {
				continue;
			}
			String[] parts = line.split(",", -1);
			if (parts.length != header.length) {
				throw new IOException("Ligne CSV invalide: " + line);
			}
			parts[pluieIndex] = normalizeYesNo(parts[pluieIndex]);
			parts[jourIndex] = normalizeDay(parts[jourIndex]);
			parts[retardIndex] = normalizeYesNo(parts[retardIndex]);
			normalized.add(String.join(",", parts));
		}

		Files.createDirectories(outputPath.getParent());
		Files.write(outputPath, normalized, StandardCharsets.UTF_8);
		return outputPath;
	}

	public static AnalysisResult runAnalysis() throws Exception {
		Path normalizedPath = normalizeCategoricalValues(INPUT_DATASET, NORMALIZED_DATASET);

		CSVDataSource<Label> dataSource = new CSVDataSource<>(normalizedPath, buildRowProcessor(), true);
		TrainTestSplitter<Label> splitter = new TrainTestSplitter<>(dataSource, 0.8, 42L);
		MutableDataset<Label> train = new MutableDataset<>(splitter.getTrain());
		MutableDataset<Label> test = new MutableDataset<>(splitter.getTest());

		Model<Label> model = new LogisticRegressionTrainer().train(train);
		BinaryMetrics metrics = computeBinaryMetrics(model, test);
		ProbabilityTreeResult tree = computeProbabilityTree(normalizedPath, "Vendredi", "Oui");
		Prediction<Label> prediction = predictRain(model, "Vendredi", "Oui");

		return new AnalysisResult(normalizedPath, model, metrics, tree, prediction);
	}

	public static Prediction<Label> predictRain(Model<Label> model, String jourSemaine, String retard) {
		Example<Label> example = new ArrayExample<>(new Label("Non"));
		example.add(new Feature("jour_semaine@" + normalizeDay(jourSemaine), 1.0));
		example.add(new Feature("retard@" + normalizeYesNo(retard), 1.0));
		return model.predict(example);
	}

	private static BinaryMetrics computeBinaryMetrics(Model<Label> model, MutableDataset<Label> test) {
		int trueOuiPredOui = 0;
		int trueOuiPredNon = 0;
		int trueNonPredOui = 0;
		int trueNonPredNon = 0;

		for (Example<Label> example : test) {
			String truth = normalizeYesNo(example.getOutput().getLabel());
			String predicted = normalizeYesNo(model.predict(example).getOutput().getLabel());
			if ("Oui".equals(truth) && "Oui".equals(predicted)) {
				trueOuiPredOui++;
			}
			else if ("Oui".equals(truth) && "Non".equals(predicted)) {
				trueOuiPredNon++;
			}
			else if ("Non".equals(truth) && "Oui".equals(predicted)) {
				trueNonPredOui++;
			}
			else if ("Non".equals(truth) && "Non".equals(predicted)) {
				trueNonPredNon++;
			}
		}

		int total = trueOuiPredOui + trueOuiPredNon + trueNonPredOui + trueNonPredNon;
		double accuracy = safeDivide(trueOuiPredOui + trueNonPredNon, total);

		double precisionOui = safeDivide(trueOuiPredOui, trueOuiPredOui + trueNonPredOui);
		double recallOui = safeDivide(trueOuiPredOui, trueOuiPredOui + trueOuiPredNon);
		double f1Oui = f1(precisionOui, recallOui);

		double precisionNon = safeDivide(trueNonPredNon, trueOuiPredNon + trueNonPredNon);
		double recallNon = safeDivide(trueNonPredNon, trueNonPredNon + trueNonPredOui);
		double f1Non = f1(precisionNon, recallNon);

		return new BinaryMetrics(
			total,
			trueOuiPredOui,
			trueOuiPredNon,
			trueNonPredOui,
			trueNonPredNon,
			accuracy,
			f1Oui,
			f1Non
		);
	}

	private static ProbabilityTreeResult computeProbabilityTree(Path normalizedPath, String jour, String retard)
		throws IOException {
		List<Map<String, String>> rows = readCsvAsMaps(normalizedPath);
		int totalRows = rows.size();
		String normalizedRetard = normalizeYesNo(retard);
		String normalizedJour = normalizeDay(jour);

		int countRetardOui = 0;
		int countVendrediEtRetardOui = 0;
		int countVendrediRetardOuiPluieOui = 0;
		int countVendrediRetardOuiPluieNon = 0;

		for (Map<String, String> row : rows) {
			if (normalizedRetard.equals(row.get("retard"))) {
				countRetardOui++;
				if (normalizedJour.equals(row.get("jour_semaine"))) {
					countVendrediEtRetardOui++;
					if ("Oui".equals(row.get("pluie"))) {
						countVendrediRetardOuiPluieOui++;
					}
					else if ("Non".equals(row.get("pluie"))) {
						countVendrediRetardOuiPluieNon++;
					}
				}
			}
		}

		double pRetardOui = safeDivide(countRetardOui, totalRows);
		double pVendrediGivenRetardOui = safeDivide(countVendrediEtRetardOui, countRetardOui);
		double pPluieOuiGivenVendrediRetardOui = safeDivide(countVendrediRetardOuiPluieOui, countVendrediEtRetardOui);
		double pPluieNonGivenVendrediRetardOui = safeDivide(countVendrediRetardOuiPluieNon, countVendrediEtRetardOui);
		double pPathPluieOui = pRetardOui * pVendrediGivenRetardOui * pPluieOuiGivenVendrediRetardOui;
		double pPathPluieNon = pRetardOui * pVendrediGivenRetardOui * pPluieNonGivenVendrediRetardOui;

		return new ProbabilityTreeResult(
			totalRows,
			countRetardOui,
			countVendrediEtRetardOui,
			countVendrediRetardOuiPluieOui,
			countVendrediRetardOuiPluieNon,
			pRetardOui,
			pVendrediGivenRetardOui,
			pPluieOuiGivenVendrediRetardOui,
			pPluieNonGivenVendrediRetardOui,
			pPathPluieOui,
			pPathPluieNon
		);
	}

	private static List<Map<String, String>> readCsvAsMaps(Path path) throws IOException {
		List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
		if (lines.size() <= 1) {
			return List.of();
		}
		String[] header = lines.get(0).split(",", -1);
		List<Map<String, String>> rows = new ArrayList<>();
		for (int i = 1; i < lines.size(); i++) {
			String line = lines.get(i);
			if (line.isBlank()) {
				continue;
			}
			String[] values = line.split(",", -1);
			Map<String, String> row = new HashMap<>();
			for (int col = 0; col < header.length && col < values.length; col++) {
				row.put(header[col], values[col]);
			}
			rows.add(row);
		}
		return rows;
	}

	private static String normalizeYesNo(String value) {
		String v = normalizeBase(value);
		if ("oui".equals(v) || "yes".equals(v)) {
			return "Oui";
		}
		if ("non".equals(v) || "no".equals(v)) {
			return "Non";
		}
		return capitalize(v);
	}

	private static String normalizeDay(String value) {
		String v = normalizeBase(value);
		return switch (v) {
			case "lundi" -> "Lundi";
			case "mardi" -> "Mardi";
			case "mercredi" -> "Mercredi";
			case "jeudi" -> "Jeudi";
			case "vendredi" -> "Vendredi";
			case "samedi" -> "Samedi";
			case "dimanche" -> "Dimanche";
			default -> capitalize(v);
		};
	}

	private static String normalizeBase(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private static int indexOf(String[] header, String expectedColumn) {
		for (int i = 0; i < header.length; i++) {
			if (expectedColumn.equals(header[i])) {
				return i;
			}
		}
		return -1;
	}

	private static String capitalize(String value) {
		if (value == null || value.isBlank()) {
			return "";
		}
		String cleaned = value.trim().toLowerCase(Locale.ROOT);
		return cleaned.substring(0, 1).toUpperCase(Locale.ROOT) + cleaned.substring(1);
	}

	private static double safeDivide(double numerator, double denominator) {
		if (denominator == 0.0) {
			return 0.0;
		}
		return numerator / denominator;
	}

	private static double f1(double precision, double recall) {
		if (precision + recall == 0.0) {
			return 0.0;
		}
		return (2.0 * precision * recall) / (precision + recall);
	}
}
