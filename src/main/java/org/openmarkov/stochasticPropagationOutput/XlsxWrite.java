package org.openmarkov.stochasticPropagationOutput;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.likelihoodWeighting.StochasticPropagation;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

/**
 * Writes the result of propagating a stochastic algorithm to a xlsx file.
 *
 * @author iagoparis
 */
class XlsxWrite {

    /**
     * The constructor is the act of writing. You don't need to assign it to a variable.
     *  @param dialog the StochasticPropagationOutputFrame that must provide as attributes:
     *               - A probNet and
     *               - A stringDatabase for localization
     * @param algorithm the StochasticPropagationAlgorithm which comes from imports.
     * @param exactPosteriorValues the posteriorValues of an exact algortihm.
     */
    XlsxWrite(StochasticPropagationOutputFrame dialog, StochasticPropagation algorithm,
            HashMap<Variable, TablePotential> exactPosteriorValues) {

        /*"********
         * Colors *
         **********/

        // Colors for the headers of variables
        final Color CHANCE_NODE_COLOR = new Color(251, 249, 153);
        final Color FINDING_NODE_COLOR = Color.GRAY;

        // Colors for the table headers
        final Color HEADER_COLOR = new Color(251, 210, 153);
        final Color HEADER_COLOR_2 = new Color(255, 220, 180);

        // Name for the spreadsheet created.
        String FILE_NAME;

        /* Save dialog */
        JFileChooser fileChooser = new JFileChooser(){
            // Ask for overwrite confirmation
            @Override
            public void approveSelection(){
                File f = getSelectedFile();
                if(f.exists() && getDialogType() == SAVE_DIALOG){
                    int result = JOptionPane.showConfirmDialog(this,"The file exists, overwrite?",
                            "Existing file",JOptionPane.YES_NO_CANCEL_OPTION);
                    switch(result){
                        case JOptionPane.YES_OPTION:
                            super.approveSelection();
                            return;
                        case JOptionPane.NO_OPTION:
                            return;
                        case JOptionPane.CLOSED_OPTION:
                            return;
                        case JOptionPane.CANCEL_OPTION:
                            cancelSelection();
                            return;
                    }
                }
                super.approveSelection();
            }
        };

        // Choose the save file
        fileChooser.setSelectedFile(new File(formatCleaner(dialog.probNet.getName()) + " "
                + dialog.algorithmName + ".xlsx"));
        int optionChosen = fileChooser.showSaveDialog(dialog);
        if (optionChosen == JFileChooser.APPROVE_OPTION) {
            FILE_NAME = fileChooser.getSelectedFile().getAbsolutePath();
            if (!FILE_NAME.endsWith(".xlsx")) {
                FILE_NAME += ".xlsx";
            }
            dialog.dispose(); // Closes the dialog
        } else {
            return; // If x button or cancel, close only save dialog
        }


        /*"*********************************
         * Getting data from the algorithm *
         ***********************************/

        // Posterior values, get them from memory instead of propagating again since this method is called write,
        // it should only write.
        HashMap<Variable, TablePotential> results = algorithm.getLastPosteriorValues();

        // Samples
        double[][] sampleStorage;
        try {
            sampleStorage = algorithm.getSamples();
            if (sampleStorage.length == 0) { // Case of empty database
                throw new NullPointerException();
            }

        } catch(NullPointerException e) { // Case of empty database and no database
            JOptionPane.showMessageDialog(dialog,
                    dialog.stringDatabase.getString("Errors.NoDatabase"),
                    dialog.stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Variables
        List<Variable> sampledVariables = algorithm.getVariablesToSample();

        // The maximum number of states defines the number of columns of the second sheet in Excel.
        int maxNStates = 0;
        for (Variable variable : sampledVariables) {
            if (variable.getNumStates() > maxNStates) {
                maxNStates = variable.getNumStates();
            }
        }

        // Evidence variables
        EvidenceCase evidence = algorithm.getFusedEvidence();
        List<Variable> evidenceVariables = evidence.getVariables();


        /*"***********************
         * Creating the workbook *
         *************************/

        XSSFWorkbook workbook = new XSSFWorkbook();

        /* Styles */

        /// Font with big emphasis for the next styles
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


        /// Font with some emphasis
        XSSFFont bigArial = workbook.createFont();
        bigArial.setFontName("Arial");
        bigArial.setFontHeightInPoints((short) 10);
        bigArial.setBold(true);

        // Chance node
        XSSFCellStyle chanceNode = workbook.createCellStyle();

        chanceNode.setFillForegroundColor(new XSSFColor(CHANCE_NODE_COLOR));
        chanceNode.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        chanceNode.setFont(bigArial);

        // Algorithm name
        XSSFCellStyle subTopTable = workbook.createCellStyle();

        subTopTable.setFont(bigArial);


        /// Font with some emphasis and white for contrast
        XSSFFont bigWhiteArial = workbook.createFont();
        bigWhiteArial.setFontName("Arial");
        bigWhiteArial.setFontHeightInPoints((short) 11);
        bigWhiteArial.setColor(new XSSFColor(new Color(255, 255, 255)));

        // Node with finding
        XSSFCellStyle findingNode = workbook.createCellStyle();

        findingNode.setFillForegroundColor(new XSSFColor(FINDING_NODE_COLOR));
        findingNode.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        findingNode.setFont(bigWhiteArial);



        // No more than four decimal places
        XSSFCellStyle smartDecimals = workbook.createCellStyle();
        smartDecimals.setDataFormat(workbook.createDataFormat().getFormat("0.0000"));

        // No more than two decimal places
        XSSFCellStyle smartFewDecimals = workbook.createCellStyle();
        smartFewDecimals.setDataFormat(workbook.createDataFormat().getFormat("0.##"));



        /*"******************
         * Sheet of samples *
         ********************/
        XSSFSheet samples = workbook.createSheet(dialog.stringDatabase.getString("SheetNames.Samples"));

        /* Title row */
        Row titlesRow = samples.createRow(0);
        titlesRow.createCell(0).setCellValue(dialog.stringDatabase.getString("ColumnTitles.SampleN"));
        for (int colNum = 1; colNum < sampledVariables.size() + 1; colNum++) { // Names of variables
            titlesRow.createCell(colNum).setCellValue(sampledVariables.get(colNum - 1).toString());
        }
        titlesRow.createCell(sampledVariables.size() + 1).setCellValue(dialog.stringDatabase.
                getString("ColumnTitles.Weight"));

        // Apply header style
        for (int colNum = 0; colNum < sampledVariables.size() + 2; colNum++) {
            titlesRow.getCell(colNum).setCellStyle(topTable);
        }

        /* Sample's rows */
        int rowNum;

        for (rowNum = 1; rowNum < algorithm.getSampleSize() + 1; rowNum++) {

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

            XSSFCellStyle coloredSample = workbook.createCellStyle(); // The style must be reinitialized or it won't update
            coloredSample.setFillForegroundColor(new XSSFColor(weightColor));
            coloredSample.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            // and set it.
            for (int colNum = 1; colNum < sampledVariables.size() + 2; colNum++) {
                sampleRow.getCell(colNum).setCellStyle(coloredSample);
            }
        }

        // Auto-size columns of first sheet
        for (int colNum = 0; colNum < sampledVariables.size() + 2; colNum++) {
            samples.autoSizeColumn(colNum);
        }


        /*"************************
         * Sheet of general stats *
         **************************/

        XSSFSheet generalStats = workbook.createSheet(dialog.stringDatabase.getString("SheetNames.GeneralStats"));

        /* Rows of algorithm data */

        rowNum = 0;
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.Algorithm"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).setCellValue(dialog.algorithmName);
        generalStats.getRow(rowNum).getCell(1).setCellStyle(subTopTable);

        rowNum++; // Row 1
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.TotalSamples"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).setCellValue(algorithm.getSampleSize());

        rowNum++; // Row 2
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.RuntimePerSample"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).
                setCellValue(algorithm.getAlgorithmExecutionTime()/algorithm.getSampleSize());
        generalStats.getRow(rowNum).getCell(1).setCellStyle(smartDecimals);

        rowNum++; // Row 3
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.Runtime"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).
                setCellValue(algorithm.getAlgorithmExecutionTime());
        generalStats.getRow(rowNum).getCell(1).setCellStyle(smartFewDecimals);

        rowNum++; // Row 4
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.ValidSamples"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).setCellValue(algorithm.getNumPositiveSamples());

        rowNum++; // Row 5
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.AccumulatedWeight"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).setCellValue(algorithm.getAccumulatedWeight());
        generalStats.getRow(rowNum).getCell(1).setCellStyle(smartFewDecimals);

        rowNum++; // Row 6
        generalStats.createRow(rowNum).createCell(0).setCellValue(dialog.stringDatabase.
                getString("RowTitles.ExactAlgorithmName"));
        generalStats.getRow(rowNum).getCell(0).setCellStyle(topTable);
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        generalStats.getRow(rowNum).createCell(1).setCellValue(dialog.stringDatabase.getString("Algorithms.Hugin"));

        // Empty row

        rowNum +=2; // rows written until now

        /* Row of titles */
        titlesRow = generalStats.createRow(rowNum);
        titlesRow.createCell(0).setCellValue(dialog.stringDatabase.getString("ColumnTitles.Variable"));

        // Big long cell for state names
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        titlesRow.createCell(1).setCellValue(dialog.stringDatabase.getString("ColumnTitles.States"));

        // Set header style
        for (int colNum = 0; colNum < 2; colNum++) {
            titlesRow.getCell(colNum).setCellStyle(centeredTopTable);
        }

        // Empty row for clarity
        if (evidenceVariables.size() > 0) {
            rowNum++ ;
        }

        // Write about evidence variables that have not been sampled
        for (Variable evidenceVariable : evidenceVariables) {
            if (!sampledVariables.contains(evidenceVariable)) {

                /* Row of names */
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

                /* Row of occurrences */
                // Write "non-sampled"
                Row occurrencesRow = generalStats.createRow(rowNum + 1);
                Cell nSamples = occurrencesRow.createCell(0);
                nSamples.setCellValue(dialog.stringDatabase.getString("RowTitles.Ocurrences"));

                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    occurrencesRow.createCell(colNum)
                            .setCellValue(dialog.stringDatabase.getString("NonSampled"));
                }

                /* Row of finding */
                // Write the finding
                Row approxProbsRow = generalStats.createRow(rowNum + 2);
                Cell approximateProbs = approxProbsRow.createCell(0);
                approximateProbs.setCellValue(dialog.stringDatabase.getString("RowTitles.Finding"));

                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    int value = 0;
                    if (evidence.getState(evidenceVariable) == colNum - 1) {
                        value = 1;
                    }
                    approxProbsRow.createCell(colNum).setCellValue(value);
                }

                // Empty row
                Row emptyRow = generalStats.createRow(rowNum + 4);
                emptyRow.setHeight((short) 120);

                rowNum += 4; // Go to the next variable (each variable uses 4 rows)
            }
        }

        rowNum++; // Empty row for clarity.

        // Write sampled variables
        for (int variablePosition = 0; variablePosition < sampledVariables.size(); variablePosition++) {

            Variable variableToWrite = sampledVariables.get(variablePosition);

            /* Row of names */
            Row namesRow = generalStats.createRow(rowNum);
            // Write the name of the variable
            Cell variableName = namesRow.createCell(0);
            variableName.setCellValue(sampledVariables.get(variablePosition).toString());

            // and then the names of its states
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                Cell stateName = namesRow.createCell(colNum);
                stateName.setCellValue(variableToWrite.getStateName(colNum - 1));
            }

            // In logical sampling, evidence variables are samples. If so, mark them as findings.
            if (evidenceVariables.contains(variableToWrite)) {
                for (int colNum = 0; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                    namesRow.getCell(colNum).setCellStyle(findingNode);
                }
            } else {
                for (int colNum = 0; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                    namesRow.getCell(colNum).setCellStyle(chanceNode);
                }
            }

            /* Row of occurrences */
            Row occurrencesRows = generalStats.createRow(rowNum + 1);
            // Write the title of the row
            Cell nSamples = occurrencesRows.createCell(0);
            nSamples.setCellValue(dialog.stringDatabase.getString("RowTitles.Ocurrences"));
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                occurrencesRows.createCell(colNum)
                        .setCellValue(getStateOccurrences(sampleStorage, variablePosition,colNum - 1));
            }

            /* Row of approximate probabilities */
            Row approxProbsRow = generalStats.createRow(rowNum + 2);
            // Write the title of the row
            Cell approximateProbs = approxProbsRow.createCell(0);
            approximateProbs.setCellValue(dialog.stringDatabase.getString("RowTitles.ApproximateProbability"));
            // Write the sampled probability
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                if (evidenceVariables.contains(variableToWrite)) {
                    // Logic Sampling: in case of a sampled evidence variable, probability = 1 for the finding.
                    int value = 0;
                    if (evidence.getState(variableToWrite) == colNum - 1) {
                        value = 1;
                    }
                    approxProbsRow.createCell(colNum).setCellValue(value);

                } else {
                    approxProbsRow.createCell(colNum)
                            .setCellValue(results.get(variableToWrite).getValues()[colNum - 1]);
                }
                approxProbsRow.getCell(colNum).setCellStyle(smartDecimals);
            }


            /* Row of exact probabilities */
            Row exactProbsRow = generalStats.createRow(rowNum + 3);
            // Write the title of the row
            Cell exactProbs = exactProbsRow.createCell(0);
            exactProbs.setCellValue(dialog.stringDatabase.getString("RowTitles.ExactProbability"));
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                exactProbsRow.createCell(colNum)
                        .setCellValue(exactPosteriorValues.get(variableToWrite).getValues()[colNum - 1]);
                exactProbsRow.getCell(colNum).setCellStyle(smartDecimals);
            }

            // Empty row
            Row emptyRow = generalStats.createRow(rowNum + 4);
            emptyRow.setHeight((short) 120);

            rowNum += 5; // Go to the next variable (each variable uses 5 rows)

        }

        // Auto-size columns of second sheet (variable column + states columns)
        for (int colNum = 0; colNum <= 1 + maxNStates; colNum++) {
            generalStats.autoSizeColumn(colNum);
        }



        /*"*****************
         * Output the file *
         *******************/
        try {
            FileOutputStream outputStream = new FileOutputStream(FILE_NAME);
            workbook.write(outputStream);
            // remember to close
            outputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println(dialog.stringDatabase.getString("Conclusion") + FILE_NAME);
    }

    /*
     * In a matrix {storage} that has samples as rows and variables as columns, take the variable in
     * {variablePosition} and return how many samples have the state of index {stateIndex} inside
     * of it.
     */
    private int getStateOccurrences(double[][] storage, int variablePosition, double stateIndex){

        int sum = 0;
        for (double[] sample : storage) {
            if (sample[variablePosition] == stateIndex) {
                sum++;
            }
        }
        return sum;
    }

    // Given a file name. Deletes the (4-1) characters after and last dot (usually the format)
    private String formatCleaner(String name) {

        if (name.contains(".")) {

            int lastPointPosition;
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
}
