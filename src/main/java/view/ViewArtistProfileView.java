package view;

import interface_adapter.view_artist_profile.ViewArtistProfileController;
import interface_adapter.view_artist_profile.ViewArtistProfileState;
import interface_adapter.view_artist_profile.ViewArtistProfileState.ArtistOption;
import interface_adapter.view_artist_profile.ViewArtistProfileViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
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
  private static final String CHOOSE_PROMPT = "Choose an artist...";
  private static final String BLANK = " ";

  private final ViewArtistProfileController controller;
  private final JTextField artistField = new JTextField(FIELD_COLUMNS);
  private final JLabel noticeLabel = new JLabel(BLANK);
  private final JPanel choicePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
  private final JTextArea profileArea = new JTextArea();
  private final Color promptColor = noticeLabel.getForeground();

  /**
   * Builds the panel.
   *
   * @param viewModel the view model to listen to
   * @param controller the controller to call when the fan searches or picks an artist
   */
  public ViewArtistProfileView(
      ViewArtistProfileViewModel viewModel, ViewArtistProfileController controller) {
    this.controller = controller;
    viewModel.addPropertyChangeListener(this);

    JButton button = new JButton("View Profile");
    button.addActionListener(event -> controller.execute(artistField.getText()));
    artistField.addActionListener(event -> controller.execute(artistField.getText()));

    JPanel top = new JPanel();
    top.add(new JLabel("Artist:"));
    top.add(artistField);
    top.add(button);

    // Errors and the "choose one" prompt share this one spot, right under the search row.
    JPanel notice = new JPanel(new BorderLayout());
    notice.add(noticeLabel, BorderLayout.NORTH);
    notice.add(choicePanel, BorderLayout.CENTER);

    JPanel north = new JPanel(new BorderLayout());
    north.add(top, BorderLayout.NORTH);
    north.add(notice, BorderLayout.CENTER);

    profileArea.setEditable(false);
    profileArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, FONT_SIZE));

    setLayout(new BorderLayout());
    add(north, BorderLayout.NORTH);
    add(new JScrollPane(profileArea), BorderLayout.CENTER);
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    ViewArtistProfileState state = (ViewArtistProfileState) event.getNewValue();
    profileArea.setText(state.getProfileText());
    profileArea.setCaretPosition(0);
    showNotice(state.getErrorMessage(), state.getPrompt());
    showChoices(state.getOptions());
  }

  private void showNotice(String error, String prompt) {
    if (!error.isEmpty()) {
      noticeLabel.setForeground(Color.RED);
      noticeLabel.setText(error);
    } else if (!prompt.isEmpty()) {
      noticeLabel.setForeground(promptColor);
      noticeLabel.setText(prompt);
    } else {
      noticeLabel.setText(BLANK);
    }
  }

  private void showChoices(List<ArtistOption> options) {
    choicePanel.removeAll();
    if (!options.isEmpty()) {
      JComboBox<ArtistOption> box = new JComboBox<>();
      box.addItem(new ArtistOption("", CHOOSE_PROMPT));
      for (ArtistOption option : options) {
        box.addItem(option);
      }
      box.addActionListener(
          event -> {
            ArtistOption chosen = (ArtistOption) box.getSelectedItem();
            if (chosen != null && !chosen.uri().isEmpty()) {
              controller.selectArtist(chosen.uri());
            }
          });
      choicePanel.add(box);
    }
    choicePanel.revalidate();
    choicePanel.repaint();
  }
}
