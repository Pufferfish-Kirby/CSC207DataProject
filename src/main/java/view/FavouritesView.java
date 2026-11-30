package view;

import entity.Country;
import interface_adapter.favourites.FavouritesController;
import interface_adapter.favourites.FavouritesState;
import interface_adapter.favourites.FavouritesViewModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/**
 * The Favourites tab: find a song, add it to the favourites, see each favourite's ranks in a
 * market, and remove favourites. It only reads the view model and only calls the controller.
 */
public final class FavouritesView extends JPanel implements ActionListener, PropertyChangeListener {
  private static final int QUERY_COLUMNS = 24;
  private static final int VISIBLE_ROWS = 8;
  private static final int GAP = 8;
  private static final String BLANK_MESSAGE = " ";

  private final FavouritesController controller;
  private final FavouritesViewModel viewModel;
  private final JTextField queryField = new JTextField(QUERY_COLUMNS);
  private final JButton findButton = new JButton("Find");
  private final DefaultListModel<String> choiceModel = new DefaultListModel<>();
  private final JList<String> choiceList = new JList<>(choiceModel);
  private final JButton addButton = new JButton("Add favourite");
  private final JComboBox<String> marketBox = new JComboBox<>();
  private final DefaultListModel<String> favouriteModel = new DefaultListModel<>();
  private final JList<String> favouriteList = new JList<>(favouriteModel);
  private final JButton removeButton = new JButton("Remove");
  private final JLabel messageLabel = new JLabel(BLANK_MESSAGE);
  private boolean rendering;

  /**
   * Builds the tab and draws the current state.
   *
   * @param controller receives the fan's actions
   * @param viewModel holds what to show
   */
  public FavouritesView(FavouritesController controller, FavouritesViewModel viewModel) {
    super(new BorderLayout(GAP, GAP));
    this.controller = controller;
    this.viewModel = viewModel;
    nameComponents();
    for (Country country : Country.values()) {
      marketBox.addItem(country.displayName());
    }
    marketBox.getAccessibleContext().setAccessibleName("Chart market");
    choiceList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    favouriteList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    choiceList.setVisibleRowCount(VISIBLE_ROWS);
    favouriteList.setVisibleRowCount(VISIBLE_ROWS);
    layOut();

    findButton.addActionListener(this);
    queryField.addActionListener(this);
    addButton.addActionListener(this);
    removeButton.addActionListener(this);
    marketBox.addActionListener(this);
    choiceList.addListSelectionListener(event -> updateButtons());
    favouriteList.addListSelectionListener(event -> updateButtons());
    viewModel.addPropertyChangeListener(this);
    render(viewModel.getState());
  }

  @Override
  public void actionPerformed(ActionEvent event) {
    final Object source = event.getSource();
    final FavouritesState state = viewModel.getState();
    if (source == findButton || source == queryField) {
      controller.search(queryField.getText(), selectedMarket());
    } else if (source == addButton && choiceList.getSelectedIndex() >= 0) {
      controller.add(state.choiceUris().get(choiceList.getSelectedIndex()), selectedMarket());
    } else if (source == removeButton && favouriteList.getSelectedIndex() >= 0) {
      controller.remove(
          state.favouriteUris().get(favouriteList.getSelectedIndex()), selectedMarket());
    } else if (source == marketBox && !rendering) {
      controller.show(selectedMarket());
    }
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    render((FavouritesState) event.getNewValue());
  }

  private void render(FavouritesState state) {
    rendering = true;
    replaceIfChanged(choiceModel, state.choiceLabels());
    replaceIfChanged(favouriteModel, state.favouriteLabels());
    marketBox.setSelectedItem(Country.fromCode(state.market()).displayName());
    messageLabel.setText(state.message().isEmpty() ? BLANK_MESSAGE : state.message());
    rendering = false;
    updateButtons();
  }

  private void updateButtons() {
    final boolean editable = viewModel.getState().editable();
    addButton.setEnabled(editable && choiceList.getSelectedIndex() >= 0);
    removeButton.setEnabled(editable && favouriteList.getSelectedIndex() >= 0);
  }

  private String selectedMarket() {
    return Country.fromDisplayName((String) marketBox.getSelectedItem()).code();
  }

  private static void replaceIfChanged(DefaultListModel<String> model, List<String> labels) {
    if (Collections.list(model.elements()).equals(labels)) {
      return;
    }
    model.clear();
    model.addAll(labels);
  }

  private void nameComponents() {
    queryField.setName("queryField");
    findButton.setName("findButton");
    choiceList.setName("choiceList");
    addButton.setName("addButton");
    marketBox.setName("marketBox");
    favouriteList.setName("favouriteList");
    removeButton.setName("removeButton");
    messageLabel.setName("messageLabel");
  }

  private void layOut() {
    final JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
    search.add(new JLabel("Song title or keywords:"));
    search.add(queryField);
    search.add(findButton);
    search.add(new JLabel("Market:"));
    search.add(marketBox);

    final JPanel choices = new JPanel(new BorderLayout());
    choices.setBorder(BorderFactory.createTitledBorder("Search results"));
    choices.add(new JScrollPane(choiceList), BorderLayout.CENTER);
    choices.add(addButton, BorderLayout.SOUTH);

    final JPanel saved = new JPanel(new BorderLayout());
    saved.setBorder(BorderFactory.createTitledBorder("Your favourites"));
    saved.add(new JScrollPane(favouriteList), BorderLayout.CENTER);
    saved.add(removeButton, BorderLayout.SOUTH);

    final JPanel lists = new JPanel(new GridLayout(2, 1, GAP, GAP));
    lists.add(choices);
    lists.add(saved);

    add(search, BorderLayout.NORTH);
    add(lists, BorderLayout.CENTER);
    add(messageLabel, BorderLayout.SOUTH);
  }
}
