package org.openmarkov.stochasticPropagationOutput;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.localize.StringDatabase;
import org.openmarkov.inference.huginPropagation.ClusterPropagation;
import org.openmarkov.inference.huginPropagation.HuginPropagation;
import org.openmarkov.inference.likelihoodWeighting.LikelihoodWeighting;
import org.openmarkov.inference.likelihoodWeighting.LogicSampling;
import org.openmarkov.inference.likelihoodWeighting.StochasticPropagation;

import javax.swing.*;
import java.util.*;


public class StorageTest {

    private double maxError; // Maximum error allowed when comparing to exact result

    private StochasticPropagation algorithm; // A place to put the algorithm instance that tests need
    public enum AlgorithmName {LIKELIHOOD_WEIGHTING, LOGIC_SAMPLING}; // Possible algorithms

    private StochasticPropagationOutputFrame dialog;
    private XlsxWriter writer;


    /**
     * Sets a five-node net as default, a max error for stochastic deviation.
     * Create a dummy dialog to anchor the xlsx writer.
     *
     * @throws Exception
     */
    @Before
    public void setUp() throws Exception {
        maxError = 2E-2;
        JFrame frame = new JFrame("Test");
        dialog = new StochasticPropagationOutputFrame(frame);
        dialog.probNet = ExampleNets.bigNet();
        dialog.stringDatabase = StringDatabase.getUniqueInstance();
    }

    /*
     * It tests the xlsx writer for stochastic propagation data in 8 cases:
     *
     * Both likelihood weighting and logic sampling with 4 evidence cases each:
     * - 0 findings
     * - 1 finding
     * - 2 findings
     * - 3 findings
     *
     * Any of the 8 cases has assertions, but they will prompt a saveDialog to ask a place to save the xlsx created.
     * Cancelling will not save the xlsx and continue with the next case.
     * There is a glitch: the message "You must open a net to export data from it" is popping but closing it
     * resumes the execution normally.
     *
     * @throws NotEvaluableNetworkException when the algorithm is incompatible with the net.
     * @throws IncompatibleEvidenceException when evidence can't be propagated by the algorithm.
     * @throws InvalidStateException when the state from the evidence is wrong.
     */
    @Test
    public void testStorage()
            throws 	InvalidStateException, IncompatibleEvidenceException, NotEvaluableNetworkException {

        AlgorithmName algorithmName;
        for (int i = 0; i < 2; i++) {
            for (int numberOfFindings = 0; numberOfFindings < 4; numberOfFindings++) {

                // Algorithm to use
                algorithmName = AlgorithmName.values()[i];
                dialog.algorithmName = algorithmName.name();
                roundByBars(algorithmName.name());


                // Get the variable list to add findings
                List<Variable> variables = dialog.probNet.getVariables();

                EvidenceCase evidence;

                switch (numberOfFindings) {

                    // No findings
                    default:
                        evidence = new EvidenceCase();
                        break;

                    // One finding: A = A1
                    case 1:
                        evidence = new EvidenceCase();
                        evidence.addFinding(new Finding(variables.get(0), 1));
                        break;

                    // Two findings: C = C0, D = D0
                    case 2:
                        evidence = new EvidenceCase();
                        evidence.addFinding(new Finding(variables.get(2), 0));
                        evidence.addFinding(new Finding(variables.get(3), 0));
                        break;

                    // Three findings: B = B1, C = C1, E = E0
                    case 3:
                        evidence = new EvidenceCase();
                        evidence.addFinding(new Finding(variables.get(1), 1));
                        evidence.addFinding(new Finding(variables.get(2), 1));
                        evidence.addFinding(new Finding(variables.get(4), 0));
                        break;
                }

                // Propagation
                algorithm = returnChosenAlgorithm(dialog.probNet, algorithmName);
                algorithm.setPostResolutionEvidence(evidence);

                // Use a small sample (because it will be printed) and activate the storing
                algorithm.setSampleSize(100);
                algorithm.setStoringSamples(true);

                HashMap<Variable, TablePotential> results = algorithm.getPosteriorValues();
                printResults(results);


                // Printing
                System.out.println(algorithm.getVariablesToSample());
                matrixPrettyPrint(algorithm.getSamples());

                // Prepare exact algorithm
                ClusterPropagation exactAlgorithm = new HuginPropagation(dialog.probNet);
                exactAlgorithm.setStorageLevel(ClusterPropagation.StorageLevel.MEDIUM);
                exactAlgorithm.compilePriorPotentials();
                exactAlgorithm.setPreResolutionEvidence(evidence);
                HashMap<Variable,TablePotential> exactPosteriorValues = exactAlgorithm.getPosteriorValues();

                // Writing
                writer = new XlsxWriter(dialog, algorithm, exactPosteriorValues, 1000);

            }


        }
    }

    /**
     * This subroutine applies an algorithm with name {@paramref name} to a {@paramref net}.
     * It was made to allows the switching of algorithms through an enum.
     *
     * @param net The net suffering the algorithm.
     * @param name The name of the algorithm.
     * @return The algorithm instance
     *
     * @throws NotEvaluableNetworkException when the algorithm is incompatible with the net.
     */
    public StochasticPropagation returnChosenAlgorithm (ProbNet net, AlgorithmName name) throws
            NotEvaluableNetworkException {
        switch (name) {
            case LIKELIHOOD_WEIGHTING:
                return new LikelihoodWeighting(net);
            case LOGIC_SAMPLING:
                return new LogicSampling(net);
            default:
                return new LikelihoodWeighting(net);

        }
    }

    /**
     * Auxiliary method that prints nicely a matrix of doubles to standard output.
     *
     * @param matrix A double[][] array.
     */
    public static void matrixPrettyPrint ( double[][] matrix){
        int rows, columns; // size of the matrix in column and rows
        rows = matrix.length;
        columns = matrix[0].length;

        System.out.println();
        for (int row = 0; row < rows; row++) {
            System.out.print("  |");
            for (int column = 0; column < columns; column++) {
                // print each element formated to create pretty columns
                if (column == 0) {
                    System.out.printf("%4.2f", matrix[row][column]);
                } else {
                    System.out.printf("%5.2f", matrix[row][column]);
                }
            }
            System.out.println("  |"); // pretty matrix bounds
        }
        System.out.println();
    } // end matrixPrettyPrint

    private void printResults (HashMap < Variable, TablePotential > results){

        // Nested class to compare variable's names and order them
        class VariableNameOrder implements Comparator<Variable> {
            public int compare(Variable v1, Variable v2) {
                String s1 = v1.toString().toLowerCase(); // Convert to lower case.
                String s2 = v2.toString().toLowerCase();
                return s1.compareTo(s2); // Compare lower-case Strings.
            }
        }

        // Ordering
        TreeMap<Variable, TablePotential> orderedLwInferenceResult =
                new TreeMap<Variable, TablePotential>(new VariableNameOrder());
        orderedLwInferenceResult.putAll(results);

        // Printing
        for (Map.Entry<Variable, TablePotential> node : orderedLwInferenceResult.entrySet()) {

            String key = node.getKey().toString();
            String value = node.getValue().toString();
            System.out.println(key + " " + value);

            // If likelihoodWeighting or LogicSampling, print more data

            System.out.println(algorithm.getNumPositiveSamples());
            System.out.println(algorithm.getPositiveSampleRatio());

        }
        System.out.println();
    }

    /**
     * Test if the format cleaner works properly. It will erase the last point and the (4-1) characters after.
     */
    @Test
    public void testFormatCleaner() {

        String[] names = new String[]{"myFirstNet.pgmx", "other..elv", ".", "h.a.r.d"};
        String[] namesWithoutFormat = new String[]{"myFirstNet", "other.", ".", "h.a.r"};
        String nameWithoutFormat;
        for (int i = 0; i < names.length; i++) {
            nameWithoutFormat = writer.formatCleaner(names[i]);
            System.out.println((names[i] + " --> " + nameWithoutFormat));
            Assert.assertEquals(nameWithoutFormat, namesWithoutFormat[i]);
        }


    }

    /*
     * Prints a string like:
     * ----------
     * - string -
     * ----------
     */
    public void roundByBars(String string) {

        // Top bar
        for (int i = 0; i < string.length() + 3; i++) {
            System.out.print("-");
        }
        System.out.println("-");

        // String
        System.out.println("- " + string + " -");

        // Bottom bar
        for (int i = 0; i < string.length() + 3; i++) {
            System.out.print("-");
        }
        System.out.println("-");
    }

}
