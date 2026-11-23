package view;

import entity.Country;
import interface_adapter.explain_song.ExplainSongController;
import interface_adapter.explain_song.ExplainSongState;
import interface_adapter.explain_song.ExplainSongViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.net.URI;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Swing screen for explaining a song's chart run. Reads only from the view model's state. */
public class ExplainSongView extends JPanel implements ActionListener, PropertyChangeListener {

  private static final int COVER_SIZE = 120;
  private static final int FIELD_COLUMNS = 24;
  private static final int FACTS_ROWS = 7;
  private static final int EXPLANATION_ROWS = 10;
  private static final int TEXT_COLUMNS = 50;
  private static final int PADDING = 10;
  private static final int GAP = 6;
  private static final float HEADING_SIZE = 18f;
  private static final String EXPLAIN_TEXT = "Explain";
  private static final String BUSY_TEXT = "Explaining...";
  private static final String UNEXPECTED_ERROR = "Something went wrong. Please try again.";

  private final ExplainSongViewModel viewModel;
  private final ExplainSongController controller;

  private final JTextField titleField = new JTextField(FIELD_COLUMNS);
  private final JTextField artistField = new JTextField(FIELD_COLUMNS);
  private final JComboBox<String> countryBox = new JComboBox<>();
  private final JTextField questionField = new JTextField(FIELD_COLUMNS);
  private final JButton explainButton = new JButton(EXPLAIN_TEXT);

  private final JLabel headingLabel = new JLabel(" ");
  private final JLabel coverLabel = new JLabel();
  private final JTextArea factsArea = new JTextArea(FACTS_ROWS, TEXT_COLUMNS);
  private final JTextArea explanationArea = new JTextArea(EXPLANATION_ROWS, TEXT_COLUMNS);
  private final JLabel errorLabel = new JLabel(" ");

  /**
   * Creates the view and registers it with the view model.
   *
   * @param viewModel the view model to listen to
   * @param controller the controller to call when the user clicks Explain
   */
  public ExplainSongView(ExplainSongViewModel viewModel, ExplainSongController controller) {
    this.viewModel = viewModel;
    this.controller = controller;
    viewModel.addPropertyChangeListener(this);

    for (Country country : Country.values()) {
      countryBox.addItem(country.displayName());
    }
    countryBox.setSelectedItem(Country.CANADA.displayName());
    explainButton.addActionListener(this);

    setLayout(new BorderLayout(0, PADDING));
    setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
    add(buildForm(), BorderLayout.NORTH);
    add(buildResults(), BorderLayout.CENTER);
  }

  private JPanel buildForm() {
    JPanel form = new JPanel(new GridBagLayout());
    addRow(form, 0, "Song title", titleField);
    addRow(form, 1, "Artist (optional)", artistField);
    addRow(form, 2, "Country", countryBox);
    addRow(form, 3, "Question (optional)", questionField);
    GridBagConstraints c = new GridBagConstraints();
    c.gridx = 1;
    c.gridy = 4;
    c.anchor = GridBagConstraints.WEST;
    c.insets = new Insets(GAP, GAP, GAP, GAP);
    form.add(explainButton, c);
    return form;
  }

  private void addRow(JPanel form, int row, String label, Component field) {
    GridBagConstraints c = new GridBagConstraints();
    c.gridy = row;
    c.insets = new Insets(GAP, GAP, GAP, GAP);
    c.anchor = GridBagConstraints.WEST;
    c.gridx = 0;
    form.add(new JLabel(label), c);
    c.gridx = 1;
    c.fill = GridBagConstraints.HORIZONTAL;
    c.weightx = 1.0;
    form.add(field, c);
  }

  private JPanel buildResults() {
    headingLabel.setFont(headingLabel.getFont().deriveFont(Font.BOLD, HEADING_SIZE));
    coverLabel.setPreferredSize(new Dimension(COVER_SIZE, COVER_SIZE));
    coverLabel.setHorizontalAlignment(SwingConstants.CENTER);
    factsArea.setEditable(false);
    explanationArea.setEditable(false);
    explanationArea.setLineWrap(true);
    explanationArea.setWrapStyleWord(true);
    errorLabel.setForeground(Color.RED);

    JPanel top = new JPanel(new BorderLayout(PADDING, 0));
    top.add(coverLabel, BorderLayout.WEST);
    top.add(factsArea, BorderLayout.CENTER);

    JPanel results = new JPanel();
    results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
    headingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    top.setAlignmentX(Component.LEFT_ALIGNMENT);
    errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    JScrollPane scroll = new JScrollPane(explanationArea);
    scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
    results.add(headingLabel);
    results.add(Box.createVerticalStrut(GAP));
    results.add(top);
    results.add(Box.createVerticalStrut(GAP));
    results.add(scroll);
    results.add(Box.createVerticalStrut(GAP));
    results.add(errorLabel);
    return results;
  }

  @Override
  public void actionPerformed(ActionEvent event) {
    final String title = titleField.getText();
    final String artist = artistField.getText();
    final String country = Objects.toString(countryBox.getSelectedItem(), "");
    final String question = questionField.getText();
    explainButton.setEnabled(false);
    explainButton.setText(BUSY_TEXT);

    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.execute(title, artist, country, question);
        return null;
      }

      @Override
      protected void done() {
        explainButton.setEnabled(true);
        explainButton.setText(EXPLAIN_TEXT);
        try {
          get();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          errorLabel.setText(UNEXPECTED_ERROR);
        }
      }
    }.execute();
  }

  @Override
  public void propertyChange(PropertyChangeEvent evt) {
    SwingUtilities.invokeLater(this::render);
  }

  private void render() {
    ExplainSongState state = viewModel.getState();
    headingLabel.setText(state.getHeading().isEmpty() ? " " : state.getHeading());
    factsArea.setText(String.join("\n", state.getKeyFacts()));
    explanationArea.setText(state.getExplanation());
    explanationArea.setCaretPosition(0);
    String error = state.getErrorMessage();
    errorLabel.setText(error == null || error.isEmpty() ? " " : error);
    loadCover(state.getCoverArtUrl());
  }

  private void loadCover(String url) {
    coverLabel.setIcon(null);
    if (url == null || url.isBlank()) {
      return;
    }
    new SwingWorker<ImageIcon, Void>() {
      @Override
      protected ImageIcon doInBackground() throws Exception {
        BufferedImage image = ImageIO.read(URI.create(url).toURL());
        if (image == null) {
          return null;
        }
        return new ImageIcon(image.getScaledInstance(COVER_SIZE, COVER_SIZE, Image.SCALE_SMOOTH));
      }

      @Override
      protected void done() {
        try {
          ImageIcon icon = get();
          boolean current = url.equals(viewModel.getState().getCoverArtUrl());
          if (icon != null && current) {
            coverLabel.setIcon(icon);
          }
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          coverLabel.setIcon(null);
        }
      }
    }.execute();
  }
}
