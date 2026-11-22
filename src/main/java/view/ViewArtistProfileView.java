package view;

import interface_adapter.view_artist_profile.ViewArtistProfileController;
import interface_adapter.view_artist_profile.ViewArtistProfileState;
import interface_adapter.view_artist_profile.ViewArtistProfileViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Swing panel for the View Artist Profile use case. */
public class ViewArtistProfileView extends JPanel implements PropertyChangeListener {
    private static final int FIELD_COLUMNS = 20;
    private static final int FONT_SIZE = 13;

    private final JTextField artistField = new JTextField(FIELD_COLUMNS);
    private final JTextArea profileArea = new JTextArea();
    private final JLabel errorLabel = new JLabel(" ");

    /**
     * Builds the panel.
     *
     * @param viewModel the view model to listen to
     * @param controller the controller to call when the button is clicked
     */
    public ViewArtistProfileView(
            ViewArtistProfileViewModel viewModel, ViewArtistProfileController controller) {
        viewModel.addPropertyChangeListener(this);

        JButton button = new JButton("View Profile");
        button.addActionListener(event -> controller.execute(artistField.getText()));
        artistField.addActionListener(event -> controller.execute(artistField.getText()));

        JPanel top = new JPanel();
        top.add(new JLabel("Artist:"));
        top.add(artistField);
        top.add(button);

        profileArea.setEditable(false);
        profileArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, FONT_SIZE));
        errorLabel.setForeground(Color.RED);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(profileArea), BorderLayout.CENTER);
        add(errorLabel, BorderLayout.SOUTH);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        ViewArtistProfileState state = (ViewArtistProfileState) event.getNewValue();
        profileArea.setText(state.getProfileText());
        profileArea.setCaretPosition(0);
        String error = state.getErrorMessage();
        errorLabel.setText(
                error.isEmpty() ? " " : "<html>" + error.replace("\n", "<br>") + "</html>");
    }
}