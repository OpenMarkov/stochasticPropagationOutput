/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.stochasticPropagationOutput;


import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.*;

import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.plugin.ToolPlugin;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.localize.StringDatabase;
import org.openmarkov.inference.huginPropagation.ClusterPropagation;
import org.openmarkov.inference.huginPropagation.HuginPropagation;
import org.openmarkov.inference.likelihoodWeighting.*;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * @author iagoparis
 */
@ToolPlugin(name = "StochasticPropagationOutput", command = "Tools.StochasticPropagationOutput") public class StochasticPropagationOutputFrame
		extends JDialog implements ActionListener {


	private ProbNet probNet;
	private EvidenceCase preResolutionEvidence;
	private EvidenceCase postResolutionEvidence;
	private String algorithmName;
	private JTextField sampleSizeText;
	private ButtonGroup algorithms;
    /**
     * Localized stringDatabase
     */
    private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();

	/**
	 * Constructor. initialises the instance.
	 *
	 * @param owner window that owns the dialog.
	 */
	public StochasticPropagationOutputFrame(JFrame owner) {
        super(owner);
        this.setTitle(stringDatabase.getString("StochasticPropagationOutput.Window"));
		try {
			probNet = MainPanel.getUniqueInstance().getMainPanelListenerAssistant().getCurrentNetworkPanel()
					.getProbNet();
            preResolutionEvidence = MainPanel.getUniqueInstance().
                    getMainPanelMenuAssistant().getCurrentNetworkPanel().getEditorPanel().getPreResolutionEvidence();
            postResolutionEvidence = MainPanel.getUniqueInstance().
                    getMainPanelMenuAssistant().getCurrentNetworkPanel().getEditorPanel().getCurrentEvidenceCase();

			if (probNet.getNumNodes() == 0) {
                JOptionPane.showMessageDialog(this, stringDatabase.getString("Errors.ZeroNet"),"Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
		} catch (NullPointerException e) {
			JOptionPane.showMessageDialog(this, stringDatabase.getString("Errors.NoNet"),"Error", JOptionPane.ERROR_MESSAGE);
			return;
		}
//		EvidenceCase preResolutionEvidence = MainPanel.getUniqueInstance().
//				getMainPanelMenuAssistant().getCurrentNetworkPanel().getEditorPanel().getPreResolutionEvidence();
		JPanel content = new JPanel();
        Border padding = BorderFactory.createEmptyBorder(10, 10, 10, 10);
        content.setBorder(padding);
		this.setContentPane(content);
		this.setLocation(300,300);
		this.setDefaultCloseOperation( JFrame.HIDE_ON_CLOSE );
		this.setVisible(true);

		// Create the content of the dialog
		content.setLayout(new GridLayout(4,1,3,3));

		// Menu

        // Algorithm buttons
        algorithms = new ButtonGroup();

        JRadioButton likelihoodWeighting = new JRadioButton(stringDatabase.getString("Algorithms.LikelihoodWeighting"));
        likelihoodWeighting.setSelected(true);
        likelihoodWeighting.setActionCommand(stringDatabase.getString("Algorithms.LikelihoodWeighting"));
        algorithms.add(likelihoodWeighting);
        content.add(likelihoodWeighting);

        JRadioButton logicSampling = new JRadioButton(stringDatabase.getString("Algorithms.LogicSampling"));
        logicSampling.setActionCommand(stringDatabase.getString("Algorithms.LogicSampling"));
        algorithms.add(logicSampling);
        content.add(logicSampling);


        // Sample text field
        JPanel sampleSize = new JPanel();
        JLabel NumberOfSamples = new JLabel(stringDatabase.getString("Dialog.NSamples"));
        sampleSize.add(NumberOfSamples);
        sampleSizeText = new JTextField(stringDatabase.getString("Dialog.DefaultSamples"));
        sampleSize.add(sampleSizeText);
        content.add(sampleSize);


        // Save to xlsx button
        JButton xlsxOutput = new JButton(stringDatabase.getString("Dialog.PrintXlsx"));
        xlsxOutput.addActionListener(this); // Only listener
        content.add(xlsxOutput);

		this.pack();  // Sizes window to preferred size of contents.
	}

	@Override
	public void actionPerformed(ActionEvent actionEvent) {

        ButtonModel algorithmButton = algorithms.getSelection();
        StochasticPropagation algorithm;
        ClusterPropagation exactAlgorithm;
        algorithmName = algorithmButton.getActionCommand();

        // Create the selected algorithm object
        try {
            if (algorithmName.equals(stringDatabase.getString("Algorithms.LikelihoodWeighting"))) {
                algorithm = new LikelihoodWeighting(probNet);
            } else if (algorithmName.equals(stringDatabase.getString("Algorithms.LogicSampling"))) {
                algorithm = new LogicSampling(probNet);
            } else {
                JOptionPane.showMessageDialog(this,
                        stringDatabase.getString("Errors.NoAlgorithm"),"Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            exactAlgorithm = new HuginPropagation(probNet);
        } catch (NotEvaluableNetworkException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.InvalidNet"), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Prepare the exact algorithm
        exactAlgorithm.setStorageLevel(ClusterPropagation.StorageLevel.MEDIUM);
        exactAlgorithm.compilePriorPotentials();

        // Set the evidence for the algorithms
        algorithm.setPreResolutionEvidence(preResolutionEvidence);
        algorithm.setPostResolutionEvidence(postResolutionEvidence);
        exactAlgorithm.setPreResolutionEvidence(preResolutionEvidence);
        // TODO make Hugin see PostResolutionEvidence
        exactAlgorithm.setPostResolutionEvidence(postResolutionEvidence);

		// Set the samples from the GUI text field into the stochastic algorithm
        try {
            int sampleSize = Integer.parseInt(sampleSizeText.getText());
            if (sampleSize < 0) {
                throw new NumberFormatException();
            }
            algorithm.setSampleSize(sampleSize);

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.WrongSamples"),"Error", JOptionPane.ERROR_MESSAGE);
            // This error should never happen since it comes from evidence.fuse and bayesian nets doesn't
            // need evidence to be fused.
            return;
        }

        // Set the stochastic algorithm to store the samples
        algorithm.setStoringSamples(true);

		// Propagate
        HashMap<Variable, TablePotential> exactPosteriorValues;
        try {
            algorithm.getPosteriorValues();
            exactPosteriorValues = exactAlgorithm.getPosteriorValues();
        } catch (IncompatibleEvidenceException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.InvalidEvidence"),"Error", JOptionPane.ERROR_MESSAGE);
            // This error should never happen since it comes from evidence.fuse and bayesian nets doesn't
            // need evidence to be fused.
            return;
        }

        // Write to xlsx
            writeToXlsx(algorithm, exactPosteriorValues);
	}

	private void closeDialog() {
	    this.dispose();
    }

    // Given a file name. Deletes the format
    public static String formatCleaner(String name) {

	    if (name.contains(".")) {

            int lastPointPosition = 0;
            String restOfName = name;

            do {
                lastPointPosition = restOfName.indexOf(".");
                restOfName = restOfName.substring(lastPointPosition + 1, restOfName.length());
            } while (restOfName.contains("."));

            if (restOfName.length() <= 4 && restOfName.length() > 0) {
                return name.substring(0, name.length() - (restOfName.length() + 1)); // One for the point
            } else {
                return name;
            }
	    } else {
	        return name;
        }
    }

    public void writeToXlsx(StochasticPropagation algorithm, HashMap<Variable, TablePotential> exactPosteriorValues) {

        // COLORS
        final Color CHANCE_NODE_COLOR = new Color(251, 249, 153);
        final Color FINDING_NODE_COLOR = Color.GRAY;

        /**
         * Colors of the table headers
         */
        final Color HEADER_COLOR = new java.awt.Color(251, 210, 153);
        final Color HEADER_COLOR_2 = new java.awt.Color(255, 220, 180);

        /**
         * Name for the spreadsheet created.
         */
        String FILE_NAME;

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(formatCleaner(probNet.getName()) + " " + algorithmName + ".xlsx"));
        int optionChosen = fileChooser.showSaveDialog(this);
        if (optionChosen == JFileChooser.APPROVE_OPTION) {
            FILE_NAME = fileChooser.getSelectedFile().getAbsolutePath();
            if (!FILE_NAME.endsWith(".xlsx")) {
                FILE_NAME += ".xlsx";
            }
            closeDialog();
        } else {
            return;
        }


        // GETTING DATA FROM THE ALGORITHM
        // Posterior values
        HashMap<Variable, TablePotential> results = algorithm.getLastPosteriorValues();

        // Samples
        double[][] sampleStorage;
        try {
            sampleStorage = algorithm.getSamples();
            if (sampleStorage.length == 0) {
                throw new NullPointerException();
            }
        } catch(NullPointerException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.NoDatabase"), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Variables
        java.util.List<Variable> sampledVariables = algorithm.getVariablesToSample(); // Extract the sampled variables
        // Their number of states (the maximum defines the number of columns of the second sheet in Excel)
        ArrayList<Integer> nStates = new ArrayList<>(); // and its possible states
        int maxNStates = 0;
        for (Variable variable : sampledVariables) {
            if (variable.getNumStates() > maxNStates) {
                maxNStates = variable.getNumStates();
            }
        }

        // Evidence variables
        EvidenceCase evidenceCase = algorithm.getPostResolutionEvidence();
        List<Variable> evidenceVariables = evidenceCase.getVariables();


        // CREATING THE WORKBOOK

        XSSFWorkbook workbook = new XSSFWorkbook();



        // Create styles

        // Font with big emphasis for the next styles
        XSSFFont bigBoldArial = workbook.createFont();
        bigBoldArial.setFontName("Arial");
        bigBoldArial.setFontHeightInPoints((short) 11);
        bigBoldArial.setBold(true);

        // Header of table
        XSSFCellStyle topTable = workbook.createCellStyle();

        topTable.setFillForegroundColor(new XSSFColor(HEADER_COLOR));
        topTable.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        topTable.setAlignment(HorizontalAlignment.LEFT);
        topTable.setFont(bigBoldArial);


        // Header of table centered
        XSSFCellStyle centeredTopTable = workbook.createCellStyle();

        centeredTopTable.setFillForegroundColor(new XSSFColor(HEADER_COLOR_2));
        centeredTopTable.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        centeredTopTable.setAlignment(HorizontalAlignment.CENTER);
        centeredTopTable.setFont(bigBoldArial);

        // Chance node
        XSSFCellStyle chanceNode = workbook.createCellStyle();

        chanceNode.setFillForegroundColor(new XSSFColor(CHANCE_NODE_COLOR));
        chanceNode.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        chanceNode.setFont(bigBoldArial);



        // Font with big emphasis and white for contrast
        XSSFFont bigWhiteArial = workbook.createFont();
        bigWhiteArial.setFontName("Arial");
        bigWhiteArial.setFontHeightInPoints((short) 11);
        bigWhiteArial.setBold(true);
        bigWhiteArial.setColor(new XSSFColor(new Color(255, 255, 255)));

        // Node with finding
        XSSFCellStyle findingNode = workbook.createCellStyle();

        findingNode.setFillForegroundColor(new XSSFColor(FINDING_NODE_COLOR));
        findingNode.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        findingNode.setFont(bigWhiteArial);

        // No more than four decimal places
        XSSFCellStyle smartDecimals = workbook.createCellStyle();
        smartDecimals.setDataFormat(workbook.createDataFormat().getFormat("0.####"));

        // No more than four decimal places
        XSSFCellStyle smartFewDecimals = workbook.createCellStyle();
        smartFewDecimals.setDataFormat(workbook.createDataFormat().getFormat("0.##"));



        // Font with a bit less emphasis
        XSSFFont boldArial = workbook.createFont();
        boldArial.setFontName("Arial");
        boldArial.setFontHeightInPoints((short) 10);
        boldArial.setBold(true);

        // Subheader of table
        XSSFCellStyle subTopTable = workbook.createCellStyle();

        subTopTable.setFont(boldArial);


        // SHEET OF SAMPLES
        XSSFSheet samples = workbook.createSheet(stringDatabase.getString("SheetNames.Samples"));

        // TITLE ROW
        Row titlesRow = samples.createRow(0);
        titlesRow.createCell(0).setCellValue(stringDatabase.getString("ColumnTitles.SampleN"));
        for (int colNum = 1; colNum < sampledVariables.size() + 1; colNum++) { // Names of variables
            titlesRow.createCell(colNum).setCellValue(sampledVariables.get(colNum - 1).toString());
        }
        titlesRow.createCell(sampledVariables.size() + 1).setCellValue(stringDatabase.
                getString("ColumnTitles.Weight"));

        // Apply header style
        for (int colNum = 0; colNum < sampledVariables.size() + 2; colNum++) {
            titlesRow.getCell(colNum).setCellStyle(topTable);
        }

        // SAMPLES ROWS
        int rowNum;

        // Limits samples printing to 1000
        int limit = 1000;
        if (sampleStorage.length < 1000) {
            limit = sampleStorage.length;
        }
        for (rowNum = 1; rowNum < limit + 1; rowNum++) {

            Row sampleRow = samples.createRow(rowNum);
            sampleRow.createCell(0).setCellValue(rowNum);
            for (int colNum = 1; colNum < sampledVariables.size() + 2; colNum++) { // Sampled states
                sampleRow.createCell(colNum).setCellValue(sampleStorage[rowNum - 1][colNum - 1]);
            }

            // Extract weight to create specific color
            double weight = sampleStorage[rowNum - 1][sampledVariables.size()];
            Color weightColor;
            if (weight == 0) {
                weightColor = new Color(255,120,120);
            } else {
                weightColor = new Color(120,255,120);
            }

            // Create the specific style to convey graphically the weight
            XSSFCellStyle coloredSample = workbook.createCellStyle(); // The style must be reinitialized
            coloredSample.setFillForegroundColor(new XSSFColor(weightColor));
            coloredSample.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            // and set it.
            for (int colNum = 1; colNum < sampledVariables.size() + 2; colNum++) {
                sampleRow.getCell(colNum).setCellStyle(coloredSample);
            }
        }
        if (rowNum == 1001) {
            Row sampleRow = samples.createRow(rowNum);
            sampleRow.createCell(0).setCellValue((sampleStorage.length - 1000) + " " +
                    stringDatabase.getString("SamplesMore"));
        }

        // Auto-size columns of first sheet
        for (int colNum = 0; colNum < sampledVariables.size() + 2; colNum++) {
            samples.autoSizeColumn(colNum);
        }


        // SHEET OF GENERAL STATS

        XSSFSheet generalStats = workbook.createSheet(stringDatabase.getString("SheetNames.GeneralStats"));

        // ROWS OF ALGORITHM DATA

        generalStats.createRow(0).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.Algorithm"));
        generalStats.getRow(0).getCell(0).setCellStyle(topTable);
        generalStats.getRow(0).createCell(1).setCellValue(algorithmName);
        generalStats.getRow(0).getCell(1).setCellStyle(subTopTable);

        generalStats.createRow(1).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.Runtime"));
        generalStats.getRow(1).getCell(0).setCellStyle(topTable);
        generalStats.getRow(1).createCell(1).
                setCellValue(algorithm.getAlgorithmExecutionTime());
        generalStats.getRow(1).getCell(1).setCellStyle(smartFewDecimals);

        generalStats.createRow(2).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.RuntimePerSample"));
        generalStats.getRow(2).getCell(0).setCellStyle(topTable);
        generalStats.getRow(2).createCell(1).
                setCellValue(algorithm.getAlgorithmExecutionTime()/algorithm.getSampleSize());
        generalStats.getRow(2).getCell(1).setCellStyle(smartDecimals);

        generalStats.createRow(3).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.TotalSamples"));
        generalStats.getRow(3).getCell(0).setCellStyle(topTable);
        generalStats.getRow(3).createCell(1).setCellValue(algorithm.getSampleSize());

        generalStats.createRow(4).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.ValidSamples"));
        generalStats.getRow(4).getCell(0).setCellStyle(topTable);
        generalStats.getRow(4).createCell(1).setCellValue(algorithm.getNumPositiveSamples());

        generalStats.createRow(5).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.AccumulatedWeight"));
        generalStats.getRow(5).getCell(0).setCellStyle(topTable);
        generalStats.getRow(5).createCell(1).setCellValue(algorithm.getAccumulatedWeight());
        generalStats.getRow(5).getCell(1).setCellStyle(smartFewDecimals);

        generalStats.createRow(6).createCell(0).setCellValue(stringDatabase.
                getString("RowTitles.ExactAlgorithmName"));
        generalStats.getRow(6).getCell(0).setCellStyle(topTable);
        generalStats.getRow(6).createCell(1).setCellValue(stringDatabase.getString("Algorithms.Hugin"));

        // Empty row

        rowNum = 8; // Rows written until here

        // ROW OF TITLES
        titlesRow = generalStats.createRow(rowNum);
        titlesRow.createCell(0).setCellValue(stringDatabase.getString("ColumnTitles.Variable"));

        // Big long cell for state names
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        titlesRow.createCell(1).setCellValue(stringDatabase.getString("ColumnTitles.States"));
        // Set header style
        for (int colNum = 0; colNum < 2; colNum++) {
            titlesRow.getCell(colNum).setCellStyle(centeredTopTable);
        }

        rowNum++ ;

        // Write about evidence variables that have not been sampled
        for (int variablePosition = 0; variablePosition < evidenceVariables.size(); variablePosition++) {

            Variable evidenceVariable = evidenceVariables.get(variablePosition);

            if (sampledVariables.indexOf(evidenceVariable) < 0) {

                // ROW OF NAMES
                Row namesRow = generalStats.createRow(rowNum);
                // Write the name of the variable
                Cell variableName = namesRow.createCell(0);
                variableName.setCellValue(evidenceVariable.toString());
                variableName.setCellStyle(findingNode); // The color marks it as a finding

                // and then the names of their states
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    Cell stateName = namesRow.createCell(colNum);
                    stateName.setCellValue(evidenceVariable.getStateName(colNum - 1));
                    stateName.setCellStyle(findingNode);
                }

                // ROW OF OCCURRENCES
                // Write non-sampled for them
                Row ocurrencesRow = generalStats.createRow(rowNum + 1);
                Cell nSamples = ocurrencesRow.createCell(0);
                nSamples.setCellValue(stringDatabase.getString("RowTitles.Ocurrences"));
                nSamples.setCellStyle(subTopTable)
                ;
                // Write non-sampled
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    ocurrencesRow.createCell(colNum)
                            .setCellValue(stringDatabase.getString("NonSampled"));
                }

                // ROW OF APPROXIMATE PROBABILITIES
                Row approxProbsRow = generalStats.createRow(rowNum + 2);
                Cell approximatedProbs = approxProbsRow.createCell(0);
                approximatedProbs.setCellValue(stringDatabase.getString("RowTitles.ApproximatedProbability"));
                approximatedProbs.setCellStyle(subTopTable);
                // Write the finding
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    int value = 0;
                    if (evidenceCase.getState(evidenceVariable) == colNum - 1) {
                        value = 1;
                    }
                    approxProbsRow.createCell(colNum).setCellValue(value);
                }


                // ROW OF EXACT PROBABILITIES
                Row exactProbsRow = generalStats.createRow(rowNum + 3);
                Cell exactProbs = exactProbsRow.createCell(0);
                exactProbs.setCellValue(stringDatabase.getString("RowTitles.ExactProbability"));
                exactProbs.setCellStyle(subTopTable);
                // Write the finding
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    int value = 0;
                    if (evidenceCase.getState(evidenceVariable) == colNum - 1) {
                        value = 1;
                    }
                    exactProbsRow.createCell(colNum).setCellValue(value);
                }


                // EMPTY ROW
                rowNum += 5;
            }
        }

        rowNum += 1; // Another empty row for clarity.

        // Position of the variable in the list. It points to the columns of the matrix of samples (sampleStorage)
        // where its sampled states are located.
        for (int variablePosition = 0; variablePosition < sampledVariables.size(); variablePosition++) {

            Variable variableToWrite = sampledVariables.get(variablePosition);

            // ROW OF NAMES
            Row namesRow = generalStats.createRow(rowNum);
            // Write the name of the variable
            Cell variableName = namesRow.createCell(0);
            variableName.setCellValue(sampledVariables.get(variablePosition).toString());

            // Then write the names of its states
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                Cell stateName = namesRow.createCell(colNum);
                stateName.setCellValue(variableToWrite.getStateName(colNum - 1));
                stateName.setCellStyle(subTopTable);
            }

            // In logical sampling, evidence variables are samples. If so, mark them as findings.
            if (evidenceVariables.indexOf(variableToWrite) >= 0) {
                for (int colNum = 0; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                    namesRow.getCell(colNum).setCellStyle(findingNode);
                }
            } else {
                for (int colNum = 0; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                    namesRow.getCell(colNum).setCellStyle(chanceNode);
                }
            }

            // ROW OF OCCURRENCES
            Row occurrencesRows = generalStats.createRow(rowNum + 1);
            // Write the title of the row: nº of samples
            Cell nSamples = occurrencesRows.createCell(0);
            nSamples.setCellValue(stringDatabase.getString("RowTitles.Ocurrences"));
            nSamples.setCellStyle(subTopTable);
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                occurrencesRows.createCell(colNum)
                        .setCellValue(getStateOccurrences(sampleStorage, variablePosition,colNum - 1));
            }

            // ROW OF APPROXIMATE PROBABILITIES
            Row approxProbsRow = generalStats.createRow(rowNum + 2);
            // Write the title of the row: Approximated probability
            Cell approximatedProbs = approxProbsRow.createCell(0);
            approximatedProbs.setCellValue(stringDatabase.getString("RowTitles.ApproximatedProbability"));
            approximatedProbs.setCellStyle(subTopTable);
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                approxProbsRow.createCell(colNum)
                        .setCellValue(results.get(variableToWrite).getValues()[colNum - 1]);
                approxProbsRow.getCell(colNum).setCellStyle(smartDecimals);
            }


            // ROW OF EXACT PROBABILITIES
            Row exactProbsRow = generalStats.createRow(rowNum + 3);
            // Write the title of the row: Approximated probability
            Cell exactProbs = exactProbsRow.createCell(0);
            exactProbs.setCellValue(stringDatabase.getString("RowTitles.ExactProbability"));
            exactProbs.setCellStyle(subTopTable);
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                exactProbsRow.createCell(colNum)
                        .setCellValue(exactPosteriorValues.get(variableToWrite).getValues()[colNum - 1]);
                exactProbsRow.getCell(colNum).setCellStyle(smartDecimals);
            }



            // EMPTY ROW
            rowNum += 5; // Go to the next variable (the for loop runs through rows five by five)

        }

        // Auto-size columns of second sheet (+ 1 in the for limit just in case)
        for (int colNum = 0; colNum < maxNStates + 2 + 1; colNum++) {
            generalStats.autoSizeColumn(colNum);
        }





        // Output the file
        try {
            FileOutputStream outputStream = new FileOutputStream(FILE_NAME);
            workbook.write(outputStream);
            // remember to close
            outputStream.close();
            // workbook.close(); is only valid in apache.poi 3.17
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println(stringDatabase.getString("Conclusion") + FILE_NAME);
    }

    /**
     * In a matrix ({@paramref storage}) that has samples as rows and variables as columns, take the variable in
     * {@paramref variablePosition} and return how many samples have the state of index {@paramref stateIndex} inside
     * of it.
     * @param storage double[][] a matrix with samples in the rows and variables in the columns.
     * @param variablePosition the column in the matrix which represents the variable you want.
     * @param stateIndex the index of the sampled state you are accumulating.
     * @return how many samples include the state of index {@paramref stateIndex} inside
     * of {@paramref storage}.
     */
    private int getStateOccurrences(double[][] storage, int variablePosition, double stateIndex){

        int sum = 0;
        for (int sampleNum = 0; sampleNum < storage.length; sampleNum++) {
            if (storage[sampleNum][variablePosition] == stateIndex) {
                sum++;
            }
        }
        return sum;
    }
}
