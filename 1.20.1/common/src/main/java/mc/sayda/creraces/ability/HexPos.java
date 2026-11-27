package mc.sayda.creraces.ability;

import net.minecraft.network.FriendlyByteBuf;

public record HexPos(int q, int r) {
    /** The research table's grid is every hex within this many steps of its centre. */
    public static final int GRID_RADIUS = 3;

    public boolean isOnGrid() {
        return Math.max(Math.abs(q), Math.max(Math.abs(r), Math.abs(q + r))) <= GRID_RADIUS;
    }

    public static HexPos decode(FriendlyByteBuf buf) {
        return new HexPos(buf.readByte(), buf.readByte());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(q);
        buf.writeByte(r);
    }
}
