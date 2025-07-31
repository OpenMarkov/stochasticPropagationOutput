package org.openmarkov.stochasticPropagationOutput;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.dialog.ExceptionDialog;
import org.openmarkov.gui.toolplugin.ToolPlugin;

import javax.swing.*;

public class StochasticPropagationOutputPlugin implements ToolPlugin {
    
    @Override public @NotNull String menuOptionText() {
        return StringDatabase.getUniqueInstance().getString("stochasticPropagationOutput", "StochasticPropagationOutput.Label");
    }
    
    @Override public void showDialog(@Nullable JFrame parent) {
        StochasticPropagationOutputFrame frame = new StochasticPropagationOutputFrame(parent);
        OpenMarkovException error = frame.boundError();
        if (error == null){
            frame.setVisible(true);
        }else{
            ExceptionDialog.show(error);
        }
    }
}
