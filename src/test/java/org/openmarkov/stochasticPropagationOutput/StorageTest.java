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
import org.openmarkov.inference.likelihoodWeighting.LikelihoodWeighting;
import org.openmarkov.inference.likelihoodWeighting.LogicSampling;
import org.openmarkov.inference.likelihoodWeighting.StochasticPropagation;

import javax.swing.*;
import java.util.*;

import static org.openmarkov.stochasticPropagationOutput.StochasticPropagationOutputFrame.*;


// TODO Make it work. It has only been moved here
public class StorageTest {

    private ProbNet defaultNet; // A default net
    private double maxError; // Maximum error allowed when comparing to exact result
    private int SAMPLE_SIZE = 10000; // A default sample size

    private StochasticPropagation algorithm; // A place to put the algorithm instance that tests need
    public enum AlgorithmName {LIKELIHOOD_WEIGHTING, LOGIC_SAMPLING}; // Possible algorithms
    private AlgorithmName defaultAlgorithm; // The default algorithm. Change it in @Before.


    /**
     * Sets a five-node net as default, a max error for stochastic deviation,
     * and most important, the default algorithm to use. If the programmer want to check
     * another algorithm, he or she should change it here.
     *
     * @throws Exception
     */
    @Before
    public void setUp() throws Exception {
        defaultNet = ExampleNets.bigNet();
        maxError = 2E-2;


        // CHOOSE YOUR ALGORITHM:
        defaultAlgorithm = AlgorithmName.LIKELIHOOD_WEIGHTING;
        // defaultAlgorithm = AlgorithmName.LOGIC_SAMPLING;

    }

    @Test
    public void testFormatCleaner() {
        String[] names = new String[]{"myFirstNet.pgmx", "other..elv", ".", "h.a.r.d"};
        String[] namesWithoutFormat = new String[]{"myFirstNet", "other.", ".", "h.a.r"};
        String nameWithoutFormat;
        for (int i = 0; i < names.length; i++) {
            nameWithoutFormat = formatCleaner(names[i]);
            System.out.println((nameWithoutFormat));
            Assert.assertEquals(nameWithoutFormat, namesWithoutFormat[i]);
        }


    }

    /**
     * Head of the storage and output test.
     * It allows to choose the net and the algorithm.
     * Read the details in testStorage() below.
     *
     * @throws NodeNotFoundException
     * @throws NotEvaluableNetworkException when the algorithm is incompatible with the net.
     * @throws IncompatibleEvidenceException when evidence can't be propagated by the algorithm.
     * @throws UnexpectedInferenceException
     * @throws InvalidStateException when the state from the evidence is wrong.
     */
    @Test
    public void testStorage() throws NodeNotFoundException, InvalidStateException, IncompatibleEvidenceException,
            NotEvaluableNetworkException, UnexpectedInferenceException {

        testStorage(ExampleNets.buildBN_asia_java(), AlgorithmName.LIKELIHOOD_WEIGHTING,2);

    }

    /**
     * testStorage() is the body of the program. It tests the sampling save and output as Excel functions.
     * It will print the variables sampled.
     * Then a matrix with the samples and a weight in the extra column
     * Finally it will output in an Excel file those results (using writeToXlsx method in
     * org.openmarkov.stochasticPropagationOutput.StochasticPropagationOutputFrame).
     *
     * @param net is the net suffering the algorithm.
     * @param AlgorithmName is what it says.
     * @throws NotEvaluableNetworkException when the algorithm is incompatible with the net.
     * @throws IncompatibleEvidenceException when evidence can't be propagated by the algorithm.
     * @throws UnexpectedInferenceException
     * @throws InvalidStateException when the state from the evidence is wrong.
     */
    public void testStorage(ProbNet net, AlgorithmName AlgorithmName, int numberOfFindings)
            throws 	InvalidStateException, IncompatibleEvidenceException, NotEvaluableNetworkException,
            UnexpectedInferenceException {

        // Test if the number of findings is implemented
        if (numberOfFindings < 0 || numberOfFindings > 3) {
            System.out.println("The number of findings that you want to test is not implemented." +
                    " Try a number from 0 to 3.");
            return;
        }
        // Get the variable list to add findings
        List<Variable> variables = net.getVariables();

        EvidenceCase evidenceCase;

        switch (numberOfFindings) {

            // No findings
            default:
                evidenceCase = new EvidenceCase();
                break;

            // One finding: A = A1
            case 1:
                evidenceCase = new EvidenceCase();
                evidenceCase.addFinding(new Finding(variables.get(0), 1));
                break;

            // Two findings: C = C0, D = D0
            case 2:
                if (net.getNumNodes() < 5) {
                    System.out.println("This net doesn't have enough nodes for this many evidence. Try" +
                            " \"ExampleNets.buildBN_asia_java()\"" +
                            " or \"ExampleNets.bigNet()\" when passing the net to testStorage().");
                }
                evidenceCase = new EvidenceCase();
                evidenceCase.addFinding(new Finding(variables.get(2), 0));
                evidenceCase.addFinding(new Finding(variables.get(3), 0));
                break;

            // Three findings: B = B1, C = C1, E = E0
            case 3:
                if (net.getNumNodes() < 5) {
                    System.out.println("This net doesn't have enough nodes for this many evidence. Try" +
                            " \"ExampleNets.buildBN_asia_java()\"" +
                            " or \"ExampleNets.bigNet()\" when passing the net to testStorage().");
                }
                evidenceCase = new EvidenceCase();
                evidenceCase.addFinding(new Finding(variables.get(1), 1));
                evidenceCase.addFinding(new Finding(variables.get(2), 1));
                evidenceCase.addFinding(new Finding(variables.get(4), 0));
                break;
        }

        // Propagation
        algorithm = returnChosenAlgorithm(net, AlgorithmName);
        algorithm.setPostResolutionEvidence(evidenceCase);

        // Use a small sample (because it will be printed) and activate the storing
        algorithm.setSampleSize(100);
        algorithm.setStoringSamples(true);

        HashMap<Variable, TablePotential> results = algorithm.getPosteriorValues();
        printResults(results);


        // Printing
        System.out.println(algorithm.getVariablesToSample());
        matrixPrettyPrint(algorithm.getSamples());
        JFrame testFrame = new JFrame();
        StochasticPropagationOutputFrame testDialog = new StochasticPropagationOutputFrame(testFrame);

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
    public StochasticPropagation returnChosenAlgorithm(ProbNet net, AlgorithmName name) throws NotEvaluableNetworkException {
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
    public static void matrixPrettyPrint(double[][] matrix) {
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

    private void printResults(HashMap<Variable,TablePotential> results) {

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


}
