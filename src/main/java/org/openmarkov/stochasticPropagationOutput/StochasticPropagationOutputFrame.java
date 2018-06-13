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

    private int DEFAULT_SAMPLES = 10000;
    protected ProbNet probNet;
    private EvidenceCase preResolutionEvidence;
    private EvidenceCase postResolutionEvidence;
    String algorithmName;

    // Gui components
    private ButtonGroup algorithms;
    private JTextField sampleSizeNumber;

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
						stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NullPointerException e) {
            JOptionPane.showMessageDialog(this, stringDatabase.getString("Errors.NoNet"),
					stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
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
        GridBagLayout mainLayout = new GridBagLayout();
        content.setLayout(mainLayout);
        GridBagConstraints constraints = new GridBagConstraints();

        // Algorithm buttons
        algorithms = new ButtonGroup(); // The round checkboxes that allow only one option enabled.
        JPanel algorithmsPanel = new JPanel();
        algorithmsPanel.setBorder(BorderFactory.createTitledBorder("Stochastic algorithm"));
        algorithmsPanel.setLayout(new GridLayout(2, 1, 1, 1));

        JRadioButton likelihoodWeighting = new JRadioButton(stringDatabase.
                getString("Algorithms.LikelihoodWeighting"));
        likelihoodWeighting.setActionCommand(stringDatabase.getString("Algorithms.LikelihoodWeighting"));
        algorithms.add(likelihoodWeighting);
        algorithmsPanel.add(likelihoodWeighting);

        JRadioButton logicSampling = new JRadioButton(stringDatabase.getString("Algorithms.LogicSampling"));
        logicSampling.setActionCommand(stringDatabase.getString("Algorithms.LogicSampling"));
        algorithms.add(logicSampling);
        algorithmsPanel.add(logicSampling);

        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weighty = 1;
        content.add(algorithmsPanel, constraints);

        likelihoodWeighting.setSelected(true); // Likelihood weighting by default


        // Sample text field
        JPanel sampleSize = new JPanel();
        JLabel NumberOfSamples = new JLabel(stringDatabase.getString("Dialog.NSamples"));
        sampleSize.add(NumberOfSamples);
        sampleSizeNumber = new JTextField(Integer.toString(DEFAULT_SAMPLES), 6);
        sampleSize.add(sampleSizeNumber);
        sampleSize.setAlignmentX(Component.LEFT_ALIGNMENT);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weighty = 0.5;
        content.add(sampleSize, constraints);

        // Save to xlsx button
        JButton xlsxOutput = new JButton(stringDatabase.getString("Dialog.PrintXlsx"));
        xlsxOutput.addActionListener(this); // Only component listened

        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.weighty = 2;
        content.add(xlsxOutput, constraints);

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
        System.out.println("I'm here");

        // Create the selected algorithms
        try {
            if (algorithmName.equals(stringDatabase.getString("Algorithms.LikelihoodWeighting"))) {
                algorithm = new LikelihoodWeighting(probNet);
            } else if (algorithmName.equals(stringDatabase.getString("Algorithms.LogicSampling"))) {
                algorithm = new LogicSampling(probNet);
            } else {
                JOptionPane.showMessageDialog(this,
                        stringDatabase.getString("Errors.NoAlgorithm"),
						stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
                return;
            }
            exactAlgorithm = new HuginPropagation(probNet);

        } catch (NotEvaluableNetworkException e) {
            JOptionPane.showMessageDialog(this,
                    stringDatabase.getString("Errors.InvalidNet"),
					stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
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
                    stringDatabase.getString("Errors.WrongSamples"),
					stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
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
                    stringDatabase.getString("Errors.InvalidEvidence"),
					stringDatabase.getString("ErrorWindow.Title.Label"), JOptionPane.ERROR_MESSAGE);
            // This error should never happen since it comes from evidence.fuse and bayesian nets doesn't
            // need evidence to be fused.
            return;
        }

        // Write to xlsx
        new XlsxWrite(this, algorithm, exactPosteriorValues);
    }
}
