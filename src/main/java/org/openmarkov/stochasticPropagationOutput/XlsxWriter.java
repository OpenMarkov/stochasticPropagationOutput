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
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

/**
 * Writes to xlsx
 *
 * @author iagoparis
 */
public class XlsxWriter {

    XlsxWriter(StochasticPropagationOutputFrame frame,
               StochasticPropagation algorithm, HashMap<Variable, TablePotential> exactPosteriorValues, int samplePrintLimit) {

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
        JFileChooser fileChooser = new JFileChooser(){ // These lines ask for overwrite confirmation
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

        fileChooser.setSelectedFile(new File(formatCleaner(frame.probNet.getName()) + " " + frame.algorithmName + ".xlsx"));
        int optionChosen = fileChooser.showSaveDialog(frame);
        if (optionChosen == JFileChooser.APPROVE_OPTION) {
            FILE_NAME = fileChooser.getSelectedFile().getAbsolutePath();
            if (!FILE_NAME.endsWith(".xlsx")) {
                FILE_NAME += ".xlsx";
            }
            frame.dispose(); // Closes the dialog
        } else {
            return; // If x button or cancel, close only save dialog
        }


        /*"*********************************
         * Getting data from the algorithm *
         ***********************************/

        // Posterior values, get them from memory instead of computing again since this method is called write,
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
            JOptionPane.showMessageDialog(frame,
                    frame.stringDatabase.getString("Errors.NoDatabase"), "Error", JOptionPane.ERROR_MESSAGE);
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

        // Styles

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



        // Font with a bit less emphasis
        XSSFFont boldArial = workbook.createFont();
        boldArial.setFontName("Arial");
        boldArial.setFontHeightInPoints((short) 10);
        boldArial.setBold(true);

        // Subheader of table
        XSSFCellStyle subTopTable = workbook.createCellStyle();

        subTopTable.setFont(boldArial);


        // No more than four decimal places
        XSSFCellStyle smartDecimals = workbook.createCellStyle();
        smartDecimals.setDataFormat(workbook.createDataFormat().getFormat("0.####"));

        // No more than four decimal places
        XSSFCellStyle smartFewDecimals = workbook.createCellStyle();
        smartFewDecimals.setDataFormat(workbook.createDataFormat().getFormat("0.##"));



        /*"******************
         * Sheet of samples *
         ********************/
        XSSFSheet samples = workbook.createSheet(frame.stringDatabase.getString("SheetNames.Samples"));

        /* Title row */
        Row titlesRow = samples.createRow(0);
        titlesRow.createCell(0).setCellValue(frame.stringDatabase.getString("ColumnTitles.SampleN"));
        for (int colNum = 1; colNum < sampledVariables.size() + 1; colNum++) { // Names of variables
            titlesRow.createCell(colNum).setCellValue(sampledVariables.get(colNum - 1).toString());
        }
        titlesRow.createCell(sampledVariables.size() + 1).setCellValue(frame.stringDatabase.
                getString("ColumnTitles.Weight"));

        // Apply header style
        for (int colNum = 0; colNum < sampledVariables.size() + 2; colNum++) {
            titlesRow.getCell(colNum).setCellStyle(topTable);
        }

        /* Samples rows */
        int rowNum;

        // Limits samples printing to 1000
        int limit = samplePrintLimit;
        if (sampleStorage.length < samplePrintLimit) {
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

        if (rowNum == limit + 1 && rowNum < sampleStorage.length) {
            Row sampleRow = samples.createRow(rowNum);
            sampleRow.createCell(0).setCellValue((sampleStorage.length - limit) + " " +
                    frame.stringDatabase.getString("SamplesMore"));
        }

        // Auto-size columns of first sheet
        for (int colNum = 0; colNum < sampledVariables.size() + 2; colNum++) {
            samples.autoSizeColumn(colNum);
        }


        /*"************************
         * Sheet of general stats *
         **************************/

        XSSFSheet generalStats = workbook.createSheet(frame.stringDatabase.getString("SheetNames.GeneralStats"));

        /* Rows of algorithm data */
        generalStats.createRow(0).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.Algorithm"));
        generalStats.getRow(0).getCell(0).setCellStyle(topTable);
        generalStats.getRow(0).createCell(1).setCellValue(frame.algorithmName);
        generalStats.getRow(0).getCell(1).setCellStyle(subTopTable);

        generalStats.createRow(1).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.Runtime"));
        generalStats.getRow(1).getCell(0).setCellStyle(topTable);
        generalStats.getRow(1).createCell(1).
                setCellValue(algorithm.getAlgorithmExecutionTime());
        generalStats.getRow(1).getCell(1).setCellStyle(smartFewDecimals);

        generalStats.createRow(2).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.RuntimePerSample"));
        generalStats.getRow(2).getCell(0).setCellStyle(topTable);
        generalStats.getRow(2).createCell(1).
                setCellValue(algorithm.getAlgorithmExecutionTime()/algorithm.getSampleSize());
        generalStats.getRow(2).getCell(1).setCellStyle(smartDecimals);

        generalStats.createRow(3).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.TotalSamples"));
        generalStats.getRow(3).getCell(0).setCellStyle(topTable);
        generalStats.getRow(3).createCell(1).setCellValue(algorithm.getSampleSize());

        generalStats.createRow(4).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.ValidSamples"));
        generalStats.getRow(4).getCell(0).setCellStyle(topTable);
        generalStats.getRow(4).createCell(1).setCellValue(algorithm.getNumPositiveSamples());

        generalStats.createRow(5).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.AccumulatedWeight"));
        generalStats.getRow(5).getCell(0).setCellStyle(topTable);
        generalStats.getRow(5).createCell(1).setCellValue(algorithm.getAccumulatedWeight());
        generalStats.getRow(5).getCell(1).setCellStyle(smartFewDecimals);

        generalStats.createRow(6).createCell(0).setCellValue(frame.stringDatabase.
                getString("RowTitles.ExactAlgorithmName"));
        generalStats.getRow(6).getCell(0).setCellStyle(topTable);
        generalStats.getRow(6).createCell(1).setCellValue(frame.stringDatabase.getString("Algorithms.Hugin"));

        // Empty row

        rowNum = 8; // ...rows written until here

        /* Row of titles */
        titlesRow = generalStats.createRow(rowNum);
        titlesRow.createCell(0).setCellValue(frame.stringDatabase.getString("ColumnTitles.Variable"));

        // Big long cell for state names
        generalStats.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, maxNStates));
        titlesRow.createCell(1).setCellValue(frame.stringDatabase.getString("ColumnTitles.States"));
        // Set header style
        for (int colNum = 0; colNum < 2; colNum++) {
            titlesRow.getCell(colNum).setCellStyle(centeredTopTable);
        }

        rowNum++ ;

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
                // Write non-sampled for them
                Row occurrencesRow = generalStats.createRow(rowNum + 1);
                Cell nSamples = occurrencesRow.createCell(0);
                nSamples.setCellValue(frame.stringDatabase.getString("RowTitles.Ocurrences"));
                nSamples.setCellStyle(subTopTable)
                ;
                // Write non-sampled
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    occurrencesRow.createCell(colNum)
                            .setCellValue(frame.stringDatabase.getString("NonSampled"));
                }

                /* Row of approximate probabilities */
                Row approxProbsRow = generalStats.createRow(rowNum + 2);
                Cell approximatedProbs = approxProbsRow.createCell(0);
                approximatedProbs.setCellValue(frame.stringDatabase.getString("RowTitles.ApproximatedProbability"));
                approximatedProbs.setCellStyle(subTopTable);
                // Write the finding
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    int value = 0;
                    if (evidence.getState(evidenceVariable) == colNum - 1) {
                        value = 1;
                    }
                    approxProbsRow.createCell(colNum).setCellValue(value);
                }


                /* Row of exact probabilities */
                Row exactProbsRow = generalStats.createRow(rowNum + 3);
                Cell exactProbs = exactProbsRow.createCell(0);
                exactProbs.setCellValue(frame.stringDatabase.getString("RowTitles.ExactProbability"));
                exactProbs.setCellStyle(subTopTable);
                // Write the finding
                for (int colNum = 1; colNum < evidenceVariable.getNumStates() + 1; colNum++) {
                    int value = 0;
                    if (evidence.getState(evidenceVariable) == colNum - 1) {
                        value = 1;
                    }
                    exactProbsRow.createCell(colNum).setCellValue(value);
                }


                /* Empty row */
                rowNum += 5;
            }
        }

        rowNum += 1; // Another empty row for clarity.

        // Write sampled variables
        for (int variablePosition = 0; variablePosition < sampledVariables.size(); variablePosition++) {

            Variable variableToWrite = sampledVariables.get(variablePosition);

            /* Row of names */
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
            // Write the title of the row: nº of samples
            Cell nSamples = occurrencesRows.createCell(0);
            nSamples.setCellValue(frame.stringDatabase.getString("RowTitles.Ocurrences"));
            nSamples.setCellStyle(subTopTable);
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                occurrencesRows.createCell(colNum)
                        .setCellValue(getStateOccurrences(sampleStorage, variablePosition,colNum - 1));
            }

            /* Row of approximate probabilities */
            Row approxProbsRow = generalStats.createRow(rowNum + 2);
            // Write the title of the row: Approximated probability
            Cell approximatedProbs = approxProbsRow.createCell(0);
            approximatedProbs.setCellValue(frame.stringDatabase.getString("RowTitles.ApproximatedProbability"));
            approximatedProbs.setCellStyle(subTopTable);
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                if (evidenceVariables.contains(variableToWrite)) {
                    // Write the finding
                    int value = 0;
                    if (evidence.getState(variableToWrite) == colNum - 1) {
                        value = 1;
                    }
                    approxProbsRow.createCell(colNum).setCellValue(value);

                } else {
                    // Write the accumulated probability
                    approxProbsRow.createCell(colNum)
                            .setCellValue(results.get(variableToWrite).getValues()[colNum - 1]);
                }
                approxProbsRow.getCell(colNum).setCellStyle(smartDecimals);
            }


            /* Row of exact probabilities */
            Row exactProbsRow = generalStats.createRow(rowNum + 3);
            // Write the title of the row: Approximated probability
            Cell exactProbs = exactProbsRow.createCell(0);
            exactProbs.setCellValue(frame.stringDatabase.getString("RowTitles.ExactProbability"));
            exactProbs.setCellStyle(subTopTable);
            // Write how many times each state has been sampled
            for (int colNum = 1; colNum < variableToWrite.getNumStates() + 1; colNum++) {
                exactProbsRow.createCell(colNum)
                        .setCellValue(exactPosteriorValues.get(variableToWrite).getValues()[colNum - 1]);
                exactProbsRow.getCell(colNum).setCellStyle(smartDecimals);
            }

            /* Empty row */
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
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println(frame.stringDatabase.getString("Conclusion") + FILE_NAME);
    }

    /*
     * In a matrix {storage} that has samples as rows and variables as columns, take the variable in
     * {variablePosition} and return how many samples have the state of index {stateIndex} inside
     * of it.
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

    // Given a file name. Deletes the (4-1) characters after and last dot (usually the format)
    private String formatCleaner(String name) {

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
}
