/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.stochasticPropagationOutput;


import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;

import org.openmarkov.gui.localize.StringDatabase;
import org.openmarkov.gui.plugin.ToolPlugin;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.inference.likelihoodWeighting.*;
// TODO Change likelihood weighting module name

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * @author iagoparis
 */
@ToolPlugin(name = "StochasticPropagationOutput", command = "Tools.StochasticPropagationOutput") public class StochasticPropagationOutputFrame
		extends JDialog implements ActionListener {



	private boolean xslxOutputOn = false;
	private ProbNet probNet;
	/**
	 * Constructor. initialises the instance.
	 *
	 * @param owner window that owns the dialog.
	 */
	public StochasticPropagationOutputFrame(JFrame owner) {
		super(owner,"Stochastic propagation algorithm output");
		try {
			probNet = MainPanel.getUniqueInstance().getMainPanelListenerAssistant().getCurrentNetworkPanel()
					.getProbNet();
		} catch (NullPointerException e) {
			//TODO Localize
			JOptionPane.showMessageDialog(this,"You must open a net to export data from it.");
			return;
		}
//		EvidenceCase preResolutionEvidence = MainPanel.getUniqueInstance().
//				getMainPanelMenuAssistant().getCurrentNetworkPanel().getEditorPanel().getPreResolutionEvidence();
		JPanel content = new JPanel();
		this.setContentPane(content);
		this.setLocation(300,300);
		this.setDefaultCloseOperation( JFrame.HIDE_ON_CLOSE );
		this.setVisible(true);

		// Create the content of the dialog
		content.setLayout(new GridLayout(3,1,3,3));

		// Buttons
		JButton likelihoodWeighting = new JButton("Likelihood Weighting");
		likelihoodWeighting.addActionListener(this);
		content.add(likelihoodWeighting);

		JButton logicSampling = new JButton("Logic Sampling");
		logicSampling.addActionListener(this);
		content.add(logicSampling);

		JCheckBox xslxOutput = new JCheckBox("Print results to a .xslx file");
		xslxOutput.addActionListener(this);
		content.add(xslxOutput);


		this.pack();  // Sizes window to preferred size of contents.
	}

	@Override
	public void actionPerformed(ActionEvent actionEvent) {
		String origin = actionEvent.getActionCommand();
		switch (origin) {
			// TODO Localize things below
			case "Likelihood Weighting":
				try {
					StochasticPropagationAlgorithm algorithm = new LikelihoodWeighting(probNet);
					if (xslxOutputOn) {
						algorithm.setStoreSamples(true);
					}
					// algorithm.getPosteriorValues(); // TODO Work out exceptions
					// Set posterior values in gui
					// new WriteToXlsx(algorithm); // This method is void but prints an xlsx file
				} catch (NotEvaluableNetworkException e) {
					JOptionPane.showMessageDialog(this, "Invalid net. Likelihood weighting only works for bayesian nets");
					return;
				}

				break;
				// close window
			case "Logic Sampling":
				// Copy the above case
				// close window
			default:
				xslxOutputOn = !xslxOutputOn;
		}
	}
}
