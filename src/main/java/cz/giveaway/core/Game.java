package cz.giveaway.core;

/** The 20 minigames. */
public enum Game {
    BOAT_RACE("Boat Race", Kind.RACE, 0xFF3AA7FF),
    RED_LIGHT("Red Light Green Light", Kind.LIGHT, 0xFFFF4A4A),
    TNT_RUN("TNT Run", Kind.SURVIVE, 0xFFFF8A2A),
    PVP_ARENA("PvP Arena", Kind.FIGHT, 0xFF46E0D0),
    KOTH("King of the Hill", Kind.SCORE, 0xFFFFD23F),
    EGG_HUNT("Egg Hunt", Kind.SCORE, 0xFFF6E3B4),
    LUCKY_BLOCK("Lucky Block", Kind.LUCK, 0xFFFFC21A),
    ELEVATOR("Elevator Drop", Kind.GROUP, 0xFFB0B8C4),
    CHAIRS("Musical Chairs", Kind.LUCK, 0xFFC68A4A),
    GLASS_BRIDGE("Glass Bridge", Kind.GROUP, 0xFF8FE8FF),
    COLOR_FLOOR("Color Floor", Kind.GROUP, 0xFFFF6FD0),
    DOORS("Mystery Doors", Kind.GROUP, 0xFF52D053),
    TUG("Tug of War", Kind.GROUP, 0xFFD9A066),
    ANVIL("Anvil Drop", Kind.GROUP, 0xFF8D93A1),
    HOT_POTATO("Hot Potato", Kind.LUCK, 0xFFFF9F68),
    WHEEL("Wheel of Fortune", Kind.LUCK, 0xFFB58CFF),
    DICE("Dice Roll", Kind.DICE, 0xFFF2F6FF),
    BALLOONS("Balloon Pop", Kind.FIGHT, 0xFFFF5A4F),
    FISHING("Fishing Contest", Kind.SCORE, 0xFF57B8E8),
    DIAMOND_DIG("Diamond Dig", Kind.SCORE, 0xFF4EF0FF);

    public enum Kind { RACE, LIGHT, SURVIVE, FIGHT, SCORE, LUCK, GROUP, DICE }

    /** How many choices a group game has (elevators, doors, sides). */
    public int groups() {
        return switch (this) {
            case GLASS_BRIDGE, TUG -> 2;
            case DOORS -> 3;
            default -> 4;
        };
    }

    public final String title;
    public final Kind kind;
    public final int color;

    Game(String title, Kind kind, int color) {
        this.title = title;
        this.kind = kind;
        this.color = color;
    }
}
