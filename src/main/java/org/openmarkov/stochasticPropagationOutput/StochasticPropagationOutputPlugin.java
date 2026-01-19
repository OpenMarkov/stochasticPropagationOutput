package org.openmarkov.stochasticPropagationOutput;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.gui.window.MainPanel;

import javax.swing.*;

public class StochasticPropagationOutputPlugin implements ToolPlugin {
    
    @Override public @NotNull String menuOptionText() {
        return StringDatabase.getUniqueInstance()
                             .getString("stochasticPropagationOutput", "StochasticPropagationOutput");
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.EXPORT;
    }
    
    @Override public int priorityInGroup() {
        return 1;
    }
    
    @Override public boolean enabled() {
        return MainPanel.getCurrentProbNet() != null;
    }
    
    @Override public void showDialog(@Nullable JFrame parent) throws Exception {
        StochasticPropagationOutputFrame frame = new StochasticPropagationOutputFrame(parent);
        Exception error = frame.boundError();
        if (error != null) {
            throw error;
        }
        frame.setVisible(true);
    }
}
