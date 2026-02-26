package org.univ_paris8.iut.montreuil.arollet;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;

import org.tribuo.Example;
import org.tribuo.Feature;
import org.tribuo.Model;
import org.tribuo.MutableDataset;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;
import org.tribuo.classification.LabelFactory;
import org.tribuo.classification.evaluation.LabelEvaluation;
import org.tribuo.classification.evaluation.LabelEvaluator;
import org.tribuo.classification.sgd.linear.LogisticRegressionTrainer;
import org.tribuo.data.columnar.FieldProcessor;
import org.tribuo.data.columnar.RowProcessor;
import org.tribuo.data.columnar.processors.field.IdentityProcessor;
import org.tribuo.data.columnar.processors.response.FieldResponseProcessor;
import org.tribuo.data.csv.CSVDataSource;
import org.tribuo.evaluation.TrainTestSplitter;
import org.tribuo.impl.ArrayExample;

public class RainPredictionModel {
	private static final Path DATASET_PATH = Paths.get("src", "main", "resources", "livraison_retards_dataset.csv");
	private static final LabelFactory LABEL_FACTORY = new LabelFactory();

	private static RowProcessor<Label> buildRowProcessor() {
		LinkedHashMap<String, FieldProcessor> fieldProcessors = new LinkedHashMap<>();
		fieldProcessors.put("jour_semaine", new IdentityProcessor("jour_semaine"));
		fieldProcessors.put("retard", new IdentityProcessor("retard"));

		FieldResponseProcessor<Label> responseProcessor =
			new FieldResponseProcessor<>("pluie", "non", LABEL_FACTORY);

		return new RowProcessor<>(responseProcessor, fieldProcessors);
	}

	public static Model<Label> trainRainModel() throws Exception {
		CSVDataSource<Label> dataSource = new CSVDataSource<>(DATASET_PATH, buildRowProcessor(), true);
		TrainTestSplitter<Label> splitter = new TrainTestSplitter<>(dataSource, 0.8, 42L);
		MutableDataset<Label> train = new MutableDataset<>(splitter.getTrain());
		return new LogisticRegressionTrainer().train(train);
	}

	public static LabelEvaluation evaluateRainModel(Model<Label> model) throws Exception {
		CSVDataSource<Label> dataSource = new CSVDataSource<>(DATASET_PATH, buildRowProcessor(), true);
		TrainTestSplitter<Label> splitter = new TrainTestSplitter<>(dataSource, 0.8, 42L);
		MutableDataset<Label> test = new MutableDataset<>(splitter.getTest());
		return new LabelEvaluator().evaluate(model, test);
	}

	public static Prediction<Label> predictRain(Model<Label> model, String jourSemaine, String retard) {
		Example<Label> example = new ArrayExample<>(new Label("non"));
		example.add(new Feature("jour_semaine@" + jourSemaine, 1.0));
		example.add(new Feature("retard@" + retard, 1.0));
		return model.predict(example);
	}

	public static void main(String[] args) throws Exception {
		Model<Label> model = trainRainModel();
		LabelEvaluation evaluation = evaluateRainModel(model);
		System.out.println("Evaluation du modele pluie (features: jour_semaine, retard):");
		System.out.println(evaluation);

		Prediction<Label> prediction = predictRain(model, "mardi", "oui");
		System.out.println("Prediction pluie pour mardi + retard=oui: " + prediction.getOutput());
	}
}
