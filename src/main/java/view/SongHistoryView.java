package view;

import entity.Country;
import interface_adapter.song_history.SongHistoryController;
import interface_adapter.song_history.SongHistoryState;
import interface_adapter.song_history.SongHistoryState.HistoryResult;
import interface_adapter.song_history.SongHistoryState.RankPoint;
import interface_adapter.song_history.SongHistoryState.SongOption;
import interface_adapter.song_history.SongHistoryViewModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.time.Day;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

/** The Swing form, key facts and rank line chart for one song's chart history. */
public final class SongHistoryView extends JPanel
    implements ActionListener, PropertyChangeListener {
  private static final int GAP = 10;
  private static final int PADDING = 16;
  private static final int INPUT_COLUMNS = 28;
  private static final int VIEW_WIDTH = 860;
  private static final int VIEW_HEIGHT = 620;

  private final SongHistoryController controller;
  private final SongHistoryViewModel viewModel;
  private final JTextField title = new JTextField(INPUT_COLUMNS);
  private final JComboBox<SongOption> choices = new JComboBox<>();
  private final JComboBox<String> market = new JComboBox<>();
  private final JLabel message = new JLabel();
  private final JTextArea facts = new JTextArea();
  private final ChartPanel rankChart = new ChartPanel(null);
  private final JPanel results = new JPanel(new BorderLayout(GAP, GAP));

  /** The song the fan picked from a shared title, kept so a country change looks it up again. */
  private String pickedUri = "";

  /** Builds the view and subscribes it to the song history view model. */
  public SongHistoryView(SongHistoryController controller, SongHistoryViewModel viewModel) {
    super(new BorderLayout(GAP, GAP));
    this.controller = controller;
    this.viewModel = viewModel;

    setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
    setPreferredSize(new Dimension(VIEW_WIDTH, VIEW_HEIGHT));
    message.putClientProperty("html.disable", true);
    for (Country country : Country.values()) {
      market.addItem(country.displayName());
    }
    market.setSelectedItem(Country.CANADA.displayName());
    add(createForm(), BorderLayout.NORTH);
    add(createResults(), BorderLayout.CENTER);

    viewModel.addPropertyChangeListener(this);
    render(viewModel.getState());
  }

  @Override
  public void actionPerformed(ActionEvent event) {
    if (event.getSource() == market && title.getText().isBlank()) {
      return;
    }
    final Country selection = Country.fromDisplayName((String) market.getSelectedItem());
    final SongOption option = (SongOption) choices.getSelectedItem();
    if (option != null) {
      pickedUri = option.uri();
    } else if (event.getSource() != market) {
      pickedUri = "";
    }
    controller.execute(title.getText(), selection.code(), pickedUri);
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    render(viewModel.getState());
  }

  private JPanel createForm() {
    final JLabel titleLabel = new JLabel("Song title");
    titleLabel.setLabelFor(title);
    title.addActionListener(this);
    final JLabel marketLabel = new JLabel("Country");
    market.addActionListener(this);
    final JButton lookUp = new JButton("Look up");
    lookUp.addActionListener(this);
    choices.getAccessibleContext().setAccessibleName("Song title matches");
    choices.setVisible(false);

    final JPanel inputs = new JPanel(new FlowLayout(FlowLayout.LEADING, GAP, 0));
    inputs.add(titleLabel);
    inputs.add(title);
    inputs.add(marketLabel);
    inputs.add(market);
    inputs.add(lookUp);

    final JPanel form = new JPanel(new BorderLayout(GAP, GAP));
    form.add(inputs, BorderLayout.NORTH);
    form.add(choices, BorderLayout.CENTER);
    form.add(message, BorderLayout.SOUTH);
    return form;
  }

  private JPanel createResults() {
    facts.setEditable(false);
    facts.setOpaque(false);
    results.add(facts, BorderLayout.NORTH);
    results.add(rankChart, BorderLayout.CENTER);
    return results;
  }

  private void render(SongHistoryState state) {
    message.setText(state.message());
    if (state.choices().isEmpty()) {
      choices.setVisible(false);
      choices.removeAllItems();
    } else {
      choices.setModel(new DefaultComboBoxModel<>(state.choices().toArray(SongOption[]::new)));
      choices.setSelectedIndex(-1);
      choices.setVisible(true);
    }
    state.result().ifPresentOrElse(this::showHistory, () -> results.setVisible(false));
    revalidate();
  }

  private void showHistory(HistoryResult result) {
    facts.setText(result.songLabel() + "\n" + String.join("\n", result.facts()));

    final TimeSeries series = new TimeSeries("Daily rank");
    LocalDate previous = null;
    for (RankPoint point : result.points()) {
      if (previous != null && !point.date().equals(previous.plusDays(1))) {
        // An empty value on the first missing day makes JFreeChart break the line there.
        series.add(day(previous.plusDays(1)), (Number) null);
      }
      series.add(day(point.date()), point.rank());
      previous = point.date();
    }
    final JFreeChart chart =
        ChartFactory.createTimeSeriesChart(
            null, "Date", "Rank (1 is best)", new TimeSeriesCollection(series), false, true, false);
    chart.getXYPlot().getRangeAxis().setInverted(true);
    ((XYLineAndShapeRenderer) chart.getXYPlot().getRenderer()).setDefaultShapesVisible(true);
    rankChart.setChart(chart);
    results.setVisible(true);
  }

  private static Day day(LocalDate date) {
    return new Day(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
  }
}
