package view;

import interface_adapter.compare_songs.CompareSongsController;
import interface_adapter.compare_songs.CompareSongsState;
import interface_adapter.compare_songs.CompareSongsState.Comparison;
import interface_adapter.compare_songs.CompareSongsState.SongOption;
import interface_adapter.compare_songs.CompareSongsViewModel;
import interface_adapter.compare_songs.ComparisonBookmarkStore;
import interface_adapter.compare_songs.ComparisonBookmarkStore.SavedPair;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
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
  private final JComboBox<Market> market = new JComboBox<>(Market.values());
  private final ComparisonBookmarkStore store;
  private final JButton save = new JButton("Save pair");
  private final JLabel message = new JLabel();
  private final JPanel results = new JPanel(new BorderLayout(GAP, GAP));
  private final DefaultTableModel tableModel = new DefaultTableModel();
  private final JTable stats = new JTable(tableModel);
  private final ChartPanel rankChart = new ChartPanel(null);

  /** Builds the view and subscribes it to the comparison view model. */
  public CompareSongsView(
      CompareSongsController controller,
      CompareSongsViewModel viewModel,
      ComparisonBookmarkStore store) {
    super(new BorderLayout(GAP, GAP));
    this.controller = controller;
    this.store = store;
    this.viewModel = viewModel;

    setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
    setPreferredSize(new Dimension(VIEW_WIDTH, VIEW_HEIGHT));
    message.putClientProperty("html.disable", true);
    add(createForm(), BorderLayout.NORTH);
    add(createResults(), BorderLayout.CENTER);

    viewModel.addPropertyChangeListener(this);
    render(viewModel.getState());
  }

  @Override
  public void actionPerformed(ActionEvent event) {
    final Market selection = (Market) market.getSelectedItem();
    controller.execute(
        firstTitle.getText(),
        secondTitle.getText(),
        selection.code,
        selectedUri(firstChoices),
        selectedUri(secondChoices));
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    render(viewModel.getState());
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
    load.addActionListener(event -> loadPair());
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
    Comparison result = viewModel.getState().comparison().orElseThrow();
    Market selected = (Market) market.getSelectedItem();
    try {
      store.save(
          new SavedPair(
              result.first().title(),
              result.first().uri(),
              result.second().title(),
              result.second().uri(),
              selected.code));
      message.setText("Comparison saved.");
    } catch (IOException error) {
      message.setText("Could not save the comparison: " + error.getMessage());
    }
  }

  private void loadPair() {
    try {
      Optional<SavedPair> saved = store.load();
      if (saved.isEmpty()) {
        message.setText("No saved comparison yet.");
        return;
      }
      SavedPair pair = saved.get();
      Market savedMarket =
          Arrays.stream(Market.values())
              .filter(item -> item.code.equals(pair.market()))
              .findFirst()
              .orElseThrow(() -> new IOException("Unknown saved market."));
      market.setSelectedItem(savedMarket);
      restoreSong(firstTitle, firstChoices, pair.firstTitle(), pair.firstUri());
      restoreSong(secondTitle, secondChoices, pair.secondTitle(), pair.secondUri());
      controller.execute(
          pair.firstTitle(),
          pair.secondTitle(),
          savedMarket.code,
          pair.firstUri(),
          pair.secondUri());
    } catch (IOException error) {
      message.setText("Could not load the comparison: " + error.getMessage());
    }
  }

  private static void restoreSong(
      JTextField field, JComboBox<SongOption> choices, String title, String uri) {
    field.setText(title);
    showChoices(choices, List.of(new SongOption(uri, title)));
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

  private enum Market {
    CANADA("Canada", "ca"),
    GLOBAL("Global", "global"),
    UNITED_STATES("United States", "us"),
    UNITED_KINGDOM("United Kingdom", "gb");

    private final String label;
    private final String code;

    Market(String label, String code) {
      this.label = label;
      this.code = code;
    }

    @Override
    public String toString() {
      return label;
    }
  }
}
