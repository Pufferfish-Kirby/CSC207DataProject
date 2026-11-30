package use_case.favourites;

import entity.FavouriteSongs;
import java.io.IOException;

/** Keeps the fan's favourite songs between sessions. */
public interface FavouritesDataAccessInterface {
  /**
   * Reads the saved favourites.
   *
   * @return the favourites, or an empty list if nothing has been saved yet
   * @throws IOException if the saved favourites exist but cannot be read
   */
  FavouriteSongs load() throws IOException;

  /**
   * Saves the favourites, replacing the previous ones only after a complete write.
   *
   * @param favourites the favourites to save
   * @throws IOException if they cannot be saved; the previously saved favourites stay as they were
   */
  void save(FavouriteSongs favourites) throws IOException;

  /**
   * Describes where the favourites are kept, for messages to the fan.
   *
   * @return a location such as a file path
   */
  String location();
}
