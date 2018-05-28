/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.stochasticPropagationOutput;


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
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.HashMap;

/**
 * Creates the plugin dialog for exporting stochastic propagation data.
 *
 * @author iagoparis
 */
@ToolPlugin(name = "StochasticPropagationOutput", command = "Tools.StochasticPropagationOutput")
public class StochasticPropagationOutputFrame extends JDialog implements ActionListener {


    protected ProbNet probNet;
    private EvidenceCase preResolutionEvidence;
    private EvidenceCase postResolutionEvidence;
    String algorithmName;

    // Gui components
    private ButtonGroup algorithms;
    private JTextField sampleSizeNumber;
    private JTextField firstSamplesNumber;
    private JCheckBox printOnly;

    /**
     * Localized stringDatabase
     */
    StringDatabase stringDatabase = StringDatabase.getUniqueInstance();

    /**
     * The constructor creates the dialog's window.
     *
     * @param owner window that owns the dialog.
     */
    public StochasticPropagationOutputFrame(JFrame owner) {
        super(owner);
        this.setTitle(stringDatabase.getString("StochasticPropagationOutput.Window"));

        // Get data from the net
        try {
            probNet = MainPanel.getUniqueInstance().getMainPanelListenerAssistant().getCurrentNetworkPanel()
                    .getProbNet();
            preResolutionEvidence = MainPanel.getUniqueInstance().
                    getMainPanelMenuAssistant().getCurrentNetworkPanel().getEditorPanel().getPreResolutionEvidence();
            postResolutionEvidence = MainPanel.getUniqueInstance().
                    getMainPanelMenuAssistant().getCurrentNetworkPanel().getEditorPanel().getCurrentEvidenceCase();

            if (probNet.getNumNodes() == 0) {
                JOptionPane.showMessageDialog(this, stringDatabase.getString("Errors.ZeroNet"),
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NullPointerException e) {
            JOptionPane.showMessageDialog(this, stringDatabase.getString("Errors.NoNet"),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Window basics
        JPanel content = new JPanel();
        Border padding = BorderFactory.createEmptyBorder(10, 10, 10, 10);
        content.setBorder(padding);
        this.setContentPane(content);
        this.setLocation(300, 300);
        this.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        this.setVisible(true);


        /*"********
         * Dialog *
         **********/
        content.setLayout(new GridLayout(5, 1, 3, 3));

        // Algorithm buttons
        algorithms = new ButtonGroup(); // The round checkboxes that allow only one option enabled.

        JRadioButton likelihoodWeighting = new JRadioButton(stringDatabase.
                getString("Algorithms.LikelihoodWeighting"));
        likelihoodWeighting.setActionCommand(stringDatabase.getString("Algorithms.LikelihoodWeighting"));
        algorithms.add(likelihoodWeighting);
        content.add(likelihoodWeighting);

        JRadioButton logicSampling = new JRadioButton(stringDatabase.getString("Algorithms.LogicSampling"));
        logicSampling.setActionCommand(stringDatabase.getString("Algorithms.LogicSampling"));
        algorithms.add(logicSampling);
        content.add(logicSampling);

        likelihoodWeighting.setSelected(true); // Likelihood weighting by default


        // Sample text field
        JPanel sampleSize = new JPanel();
        JLabel NumberOfSamples = new JLabel(stringDatabase.getString("Dialog.NSamples"));
        sampleSize.add(NumberOfSamples);
        sampleSizeNumber = new JTextField(stringDatabase.getString("Dialog.DefaultSamples"));
        sampleSize.add(sampleSizeNumber);
        content.add(sampleSize);

        // Print only the first n samples checkbox
        JPanel firstN = new JPanel();
        printOnly = new JCheckBox(stringDatabase.getString("Dialog.PrintOnly"));
        printOnly.setSelected(true);
        firstN.add(printOnly);
        firstSamplesNumber = new JTextField(stringDatabase.getString("Dialog.DefaultFirstSamples"));
        firstN.add(firstSamplesNumber);
        JLabel samplesWord = new JLabel(stringDatabase.getString("SheetNames.Samples").toLowerCase());
        firstN.add(samplesWord);
        content.add(firstN);

        // Save to xlsx button
        JButton xlsxOutput = new JButton(stringDatabase.getString("Dialog.PrintXlsx"));
        xlsxOutput.addActionListener(this); // Only component listened
        content.add(xlsxOutput);

        this.pack();  // Sizes window to preferred size of contents.
    }

    // Listener for the dialog events. It only listens to the xlsx button
    // and retrieves data from attributes of the dialog.
    @Override
    public void actionPerformed(ActionEvent actionEvent) {

        ButtonModel algorithmButton = algorithms.getSelection();
        StochasticPropagation algorithm;
        ClusterPropagation exactAlgorithm;
        algorithmName = algorithmButton.getActionCommand();

        // Create the selected algorithms
        try {
            if (algorithmName.equals(stringDatabase.getString("Algorithms.LikelihoodWeighting"))) {
                algorithm = new LikelihoodWeighting(probNet);
            } else if (algorithmName.equals(stringDatabase.getString("Algorithms.LogicSampling"))) {
                algorithm = new LogicSampling(probNet);
            } else {
                JOptionPane.showMessageDialog(this,
                        stringDatabase.getString("Errors.NoAlgorithm"), "Error", JOptionPane.ERROR_MESSAGE);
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

        // Set the evidence in the algorithms
        algorithm.setPreResolutionEvidence(preResolutionEvidence);
        algorithm.setPostResolutionEvidence(postResolutionEvidence);
        exactAlgorithm.setPreResolutionEvidence(preResolutionEvidence);
        exactAlgorithm.setPostResolutionEvidence(postResolutionEvidence);

        // Set the sample size from the GUI text field into the stochastic algorithm
        int sampleSize;
        try {
            sampleSize = Integer.parseInt(sampleSizeNumber.getText());
            if (sampleSize < 0) {
                throw new NumberFormatException(); //
            }
            algorithm.setSampleSize(sampleSize);

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.WrongSamples"), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Set the stochastic algorithm to store the samples
        algorithm.setStoringSamples(true);


        // Set the limit of printed samples from the GUI text field for the writing action
        int samplePrintLimit;
        try {
            if (printOnly.isSelected()) {
                samplePrintLimit = Integer.parseInt(firstSamplesNumber.getText());
                if (samplePrintLimit <= 0) {
                    throw new NumberFormatException(); //
                }
            } else {
                samplePrintLimit = sampleSize;
            }

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.WrongSamples"), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Propagate
        HashMap<Variable, TablePotential> exactPosteriorValues;
        try {
            algorithm.getPosteriorValues();
            exactPosteriorValues = exactAlgorithm.getPosteriorValues();
        } catch (IncompatibleEvidenceException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.InvalidEvidence"), "Error", JOptionPane.ERROR_MESSAGE);
            // This error should never happen since it comes from evidence.fuse and bayesian nets doesn't
            // need evidence to be fused.
            return;
        }

        // Write to xlsx
        new XlsxWrite(this, algorithm, exactPosteriorValues, samplePrintLimit);
    }
}
