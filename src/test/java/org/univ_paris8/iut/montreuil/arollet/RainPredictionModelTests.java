package org.univ_paris8.iut.montreuil.arollet;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.tribuo.Model;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;
import org.tribuo.classification.evaluation.LabelEvaluation;

public class RainPredictionModelTests {
	@Test
	void trainEvaluateAndPredictRain() throws Exception {
		Model<Label> model = RainPredictionModel.trainRainModel();
		assertNotNull(model, "Le modele pluie ne doit pas etre null");

		LabelEvaluation evaluation = RainPredictionModel.evaluateRainModel(model);
		assertTrue(evaluation.accuracy() >= 0.5, "L'accuracy doit etre exploitable");

		Prediction<Label> prediction = RainPredictionModel.predictRain(model, "jeudi", "oui");
		assertNotNull(prediction, "La prediction pluie ne doit pas etre null");
		assertNotNull(prediction.getOutput(), "La sortie de prediction ne doit pas etre null");
	}
}
