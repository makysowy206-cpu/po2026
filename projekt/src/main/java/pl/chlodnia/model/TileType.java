package pl.chlodnia.model;

/**
 * Typ pojedynczego kafelka na siatce magazynu 2D.
 */
public enum TileType {
    FLOOR,          // Zwykła posadzka chłodnicza
    WALL,           // Ściana izolacyjna / nośna
    CORRIDOR_FLOOR, // Posadzka korytarza transportowego
    LOADING_DOCK    // Rampa przeładunkowa
}
