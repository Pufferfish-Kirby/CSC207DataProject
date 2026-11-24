package view;

import interface_adapter.view_artist_profile.ViewArtistProfileController;
import interface_adapter.view_artist_profile.ViewArtistProfileState;
import interface_adapter.view_artist_profile.ViewArtistProfileState.ArtistOption;
import interface_adapter.view_artist_profile.ViewArtistProfileViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
  private final JComboBox<ArtistOption> choices = new JComboBox<>();
  private String searchedName = "";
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
    choices.getAccessibleContext().setAccessibleName("Matching artists");
    choices.setVisible(false);
    ActionListener search =
        event -> {
          String name = artistField.getText().strip();
          ArtistOption selected = (ArtistOption) choices.getSelectedItem();
          String uri =
              searchedName.equalsIgnoreCase(name) && selected != null ? selected.uri() : "";
          searchedName = name;
          controller.execute(name, uri);
        };
    button.addActionListener(search);
    artistField.addActionListener(search);

    JPanel top = new JPanel();
    top.add(new JLabel("Artist:"));
    top.add(artistField);
    top.add(button);
    JPanel form = new JPanel(new BorderLayout());
    form.add(top, BorderLayout.NORTH);
    form.add(choices, BorderLayout.SOUTH);

    profileArea.setEditable(false);
    profileArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, FONT_SIZE));
    errorLabel.putClientProperty("html.disable", true);
    errorLabel.setForeground(Color.RED);

    setLayout(new BorderLayout());
    add(form, BorderLayout.NORTH);
    add(new JScrollPane(profileArea), BorderLayout.CENTER);
    add(errorLabel, BorderLayout.SOUTH);
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    ViewArtistProfileState state = (ViewArtistProfileState) event.getNewValue();
    profileArea.setText(state.getProfileText());
    profileArea.setCaretPosition(0);
    choices.setModel(new DefaultComboBoxModel<>(state.getChoices().toArray(ArtistOption[]::new)));
    choices.setSelectedIndex(-1);
    choices.setVisible(!state.getChoices().isEmpty());
    String error = state.getErrorMessage();
    errorLabel.setText(error.isEmpty() ? " " : error);
  }
}
