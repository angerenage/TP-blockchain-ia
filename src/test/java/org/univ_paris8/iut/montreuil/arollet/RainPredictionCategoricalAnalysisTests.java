package org.univ_paris8.iut.montreuil.arollet;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;

public class RainPredictionCategoricalAnalysisTests {
	@Test
	void buildNewModelAndReportMetrics() throws Exception {
		RainPredictionCategoricalAnalysis.AnalysisResult result = RainPredictionCategoricalAnalysis.runAnalysis();

		assertNotNull(result.model(), "Le nouveau modele ne doit pas etre null");
		assertTrue(result.metrics().accuracy() >= 0.5, "Accuracy insuffisante pour ce dataset");
		assertNotNull(result.prediction(), "La prediction ne doit pas etre null");
		assertNotNull(result.prediction().getOutput(), "La sortie predite ne doit pas etre null");

		printReport(result);
	}

	private static void printReport(RainPredictionCategoricalAnalysis.AnalysisResult result) {
		RainPredictionCategoricalAnalysis.BinaryMetrics m = result.metrics();
		RainPredictionCategoricalAnalysis.ProbabilityTreeResult t = result.probabilityTree();
		Prediction<Label> p = result.prediction();

		System.out.println("===== Normalisation des valeurs categorielle =====");
		System.out.println("pluie : oui/non -> Oui/Non");
		System.out.println("retard : oui/non -> Oui/Non");
		System.out.println("jour_semaine : lundi..dimanche -> Lundi..Dimanche");
		System.out.println("dataset normalise : " + result.normalizedDatasetPath());

		System.out.println("===== Nouveau modele de prediction =====");
		System.out.println("Cible = pluie, Variables = jour_semaine + retard");

		System.out.println("===== Metriques =====");
		System.out.println(String.format(Locale.ROOT, "accuracy = %.4f", m.accuracy()));
		System.out.println(String.format(Locale.ROOT, "f1(Oui) = %.4f", m.f1Oui()));
		System.out.println(String.format(Locale.ROOT, "f1(Non) = %.4f", m.f1Non()));
		System.out.println("Matrice de confusion (Reel x Predit):");
		System.out.println("          Oui    Non");
		System.out.println(String.format(Locale.ROOT, "Reel Oui  %3d    %3d", m.trueOuiPredOui(), m.trueOuiPredNon()));
		System.out.println(String.format(Locale.ROOT, "Reel Non  %3d    %3d", m.trueNonPredOui(), m.trueNonPredNon()));

		System.out.println("===== Arbre de probabilites (Vendredi, Retard=Oui) =====");
		System.out.println(String.format(Locale.ROOT, "P(Retard=Oui) = %.4f", t.pRetardOui()));
		System.out.println(
			String.format(Locale.ROOT, "P(Jour=Vendredi | Retard=Oui) = %.4f", t.pVendrediGivenRetardOui())
		);
		System.out.println(
			String.format(Locale.ROOT, "P(Pluie=Oui | Vendredi, Retard=Oui) = %.4f", t.pPluieOuiGivenVendrediRetardOui())
		);
		System.out.println(
			String.format(Locale.ROOT, "P(Pluie=Non | Vendredi, Retard=Oui) = %.4f", t.pPluieNonGivenVendrediRetardOui())
		);
		System.out.println(
			String.format(Locale.ROOT, "Probabilite du chemin (Retard=Oui -> Vendredi -> Pluie=Oui) = %.4f", t.pPathPluieOui())
		);
		System.out.println(
			String.format(Locale.ROOT, "Probabilite du chemin (Retard=Oui -> Vendredi -> Pluie=Non) = %.4f", t.pPathPluieNon())
		);

		System.out.println("===== Prediction demandee =====");
		System.out.println("Echantillon: jour_semaine=Vendredi, retard=Oui");
		System.out.println("Prediction: " + p.getOutput());
	}
}
