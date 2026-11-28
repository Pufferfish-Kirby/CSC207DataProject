package view;

import entity.Country;
import interface_adapter.compare_songs.CompareSongsController;
import interface_adapter.compare_songs.CompareSongsState;
import interface_adapter.compare_songs.CompareSongsState.Comparison;
import interface_adapter.compare_songs.CompareSongsState.RestoredPair;
import interface_adapter.compare_songs.CompareSongsState.SongOption;
import interface_adapter.compare_songs.CompareSongsViewModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.data.category.DefaultCategoryDataset;

/** The Swing form, table, and rank chart for comparing two songs. */
public final class CompareSongsView extends JPanel
    implements ActionListener, PropertyChangeListener {
  private static final int GAP = 10;
  private static final int PADDING = 16;
  private static final int INPUT_COLUMNS = 24;
  private static final int TABLE_ROW_HEIGHT = 24;
  private static final int VIEW_WIDTH = 860;
  private static final int VIEW_HEIGHT = 620;
  private static final String FIRST_SONG = "Song 1";
  private static final String SECOND_SONG = "Song 2";

  private final CompareSongsController controller;
  private final CompareSongsViewModel viewModel;
  private final JTextField firstTitle = new JTextField(INPUT_COLUMNS);
  private final JTextField secondTitle = new JTextField(INPUT_COLUMNS);
  private final JComboBox<SongOption> firstChoices = new JComboBox<>();
  private final JComboBox<SongOption> secondChoices = new JComboBox<>();
  private final JComboBox<String> market = new JComboBox<>();
  private final JButton save = new JButton("Save pair");
  private final JLabel message = new JLabel();
  private final JPanel results = new JPanel(new BorderLayout(GAP, GAP));
  private final DefaultTableModel tableModel = new DefaultTableModel();
  private final JTable stats = new JTable(tableModel);
  private final ChartPanel rankChart = new ChartPanel(null);

  /** Builds the view and subscribes it to the comparison view model. */
  public CompareSongsView(CompareSongsController controller, CompareSongsViewModel viewModel) {
    super(new BorderLayout(GAP, GAP));
    this.controller = controller;
    this.viewModel = viewModel;

    setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
    setPreferredSize(new Dimension(VIEW_WIDTH, VIEW_HEIGHT));
    message.putClientProperty("html.disable", true);
    for (Country country : List.of(Country.CANADA, Country.GLOBAL, Country.US, Country.UK)) {
      market.addItem(country.displayName());
    }
    add(createForm(), BorderLayout.NORTH);
    add(createResults(), BorderLayout.CENTER);

    viewModel.addPropertyChangeListener(this);
    render(viewModel.getState());
  }

  @Override
  public void actionPerformed(ActionEvent event) {
    controller.execute(
        firstTitle.getText(),
        secondTitle.getText(),
        selectedMarket().code(),
        selectedUri(firstChoices),
        selectedUri(secondChoices));
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    if (event.getNewValue() instanceof RestoredPair pair) {
      market.setSelectedItem(pair.market());
      restoreSong(firstTitle, firstChoices, pair.first());
      restoreSong(secondTitle, secondChoices, pair.second());
    } else if (event.getNewValue() instanceof String status) {
      message.setText(status);
    } else {
      render(viewModel.getState());
    }
  }

  private JPanel createForm() {
    final JPanel titles = new JPanel(new GridLayout(1, 2, GAP, 0));
    titles.add(createSongField("First song title", firstTitle, firstChoices));
    titles.add(createSongField("Second song title", secondTitle, secondChoices));

    final JLabel marketLabel = new JLabel("Chart market");
    marketLabel.setLabelFor(market);
    market.addItemListener(event -> invalidateResult());
    final JButton compare = new JButton("Compare");
    compare.addActionListener(this);
    final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, GAP, 0));
    actions.add(marketLabel);
    actions.add(market);
    actions.add(compare);
    save.addActionListener(event -> savePair());
    JButton load = new JButton("Load saved pair");
    load.addActionListener(event -> controller.loadPair());
    actions.add(save);
    actions.add(load);

    final JPanel form = new JPanel(new BorderLayout(GAP, GAP));
    form.add(titles, BorderLayout.NORTH);
    form.add(actions, BorderLayout.CENTER);
    form.add(message, BorderLayout.SOUTH);
    return form;
  }

  private JPanel createSongField(String name, JTextField field, JComboBox<SongOption> choices) {
    final JLabel label = new JLabel(name);
    label.setLabelFor(field);
    field.addActionListener(this);
    choices.getAccessibleContext().setAccessibleName(name + " matches");
    choices.addItemListener(event -> invalidateResult());
    choices.setVisible(false);
    clearChoicesOnEdit(field, choices);

    final JPanel input = new JPanel(new BorderLayout(0, GAP));
    input.add(label, BorderLayout.NORTH);
    final JButton find = new JButton("Find");
    find.getAccessibleContext().setAccessibleName("Find matches for " + name);
    find.addActionListener(event -> controller.findSongs(field.getText(), field == firstTitle));
    input.add(field, BorderLayout.CENTER);
    input.add(find, BorderLayout.LINE_END);
    input.add(choices, BorderLayout.SOUTH);
    return input;
  }

  private JPanel createResults() {
    stats.setDefaultEditor(Object.class, null);
    stats.setRowHeight(TABLE_ROW_HEIGHT);
    stats.getTableHeader().setReorderingAllowed(false);
    final JPanel table = new JPanel(new BorderLayout());
    table.add(stats.getTableHeader(), BorderLayout.NORTH);
    table.add(stats, BorderLayout.CENTER);
    results.add(table, BorderLayout.NORTH);
    results.add(rankChart, BorderLayout.CENTER);
    return results;
  }

  private void render(CompareSongsState state) {
    showChoices(firstChoices, state.firstChoices());
    showChoices(secondChoices, state.secondChoices());
    save.setEnabled(state.comparison().isPresent());
    message.setText(state.message());
    state.comparison().ifPresentOrElse(this::showComparison, () -> results.setVisible(false));
  }

  private void savePair() {
    viewModel
        .getState()
        .comparison()
        .ifPresent(result -> controller.savePair(result, selectedMarket().code()));
  }

  private Country selectedMarket() {
    return Country.fromDisplayName((String) market.getSelectedItem());
  }

  private static void restoreSong(
      JTextField field, JComboBox<SongOption> choices, SongOption song) {
    field.setText(song.label());
    showChoices(choices, List.of(song));
    choices.setSelectedIndex(0);
  }

  private void invalidateResult() {
    save.setEnabled(false);
    results.setVisible(false);
    message.setText("Click Compare to update the comparison.");
  }

  private void showComparison(Comparison comparison) {
    final String[] headers = {
      "Metric",
      FIRST_SONG + " · " + comparison.first().label(),
      SECOND_SONG + " · " + comparison.second().label()
    };
    final String[][] rows =
        comparison.metrics().stream()
            .map(metric -> new String[] {metric.label(), metric.firstValue(), metric.secondValue()})
            .toArray(String[][]::new);
    tableModel.setDataVector(rows, headers);

    final DefaultCategoryDataset ranks = new DefaultCategoryDataset();
    ranks.addValue(comparison.first().bestRank(), FIRST_SONG, "Best rank");
    ranks.addValue(comparison.second().bestRank(), SECOND_SONG, "Best rank");
    ranks.addValue(comparison.first().averageRank(), FIRST_SONG, "Average rank (recorded days)");
    ranks.addValue(comparison.second().averageRank(), SECOND_SONG, "Average rank (recorded days)");
    rankChart.setChart(ChartFactory.createBarChart(null, null, "Rank (lower is better)", ranks));
    results.setVisible(true);
  }

  private static void showChoices(JComboBox<SongOption> combo, List<SongOption> options) {
    if (!options.isEmpty()) {
      combo.setModel(new DefaultComboBoxModel<>(options.toArray(SongOption[]::new)));
      combo.setSelectedIndex(-1);
      combo.setVisible(true);
    }
  }

  private void clearChoicesOnEdit(JTextField field, JComboBox<SongOption> choices) {
    field
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {
              @Override
              public void insertUpdate(DocumentEvent event) {
                clearChoices();
              }

              @Override
              public void removeUpdate(DocumentEvent event) {
                clearChoices();
              }

              @Override
              public void changedUpdate(DocumentEvent event) {
                clearChoices();
              }

              private void clearChoices() {
                choices.setVisible(false);
                choices.removeAllItems();
                invalidateResult();
              }
            });
  }

  private static String selectedUri(JComboBox<SongOption> choices) {
    final SongOption option = (SongOption) choices.getSelectedItem();
    return option == null ? "" : option.uri();
  }
}
