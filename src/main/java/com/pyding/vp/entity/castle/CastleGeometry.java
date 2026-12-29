package com.pyding.vp.entity.castle;

import java.util.*;
import java.util.function.IntPredicate;
import java.util.function.IntBinaryOperator;

public final class CastleGeometry {
    public static final int RADIUS = 12, WALL = 10, HEIGHT = 10, LIFETIME = 400;
    public static final int WALL_THICKNESS = 2, WALL_BODY_HEIGHT = 7, GATE_HALF_WIDTH = 1, GATE_HEIGHT = 3;
    public static final int FALL_TICKS = 7, FALL_HEIGHT = 7, BUILD_TICKS = 27;
    public static final int FROST_INTERVAL = 40, SLOW_TICKS = 45, SLOW_AMPLIFIER = 1;
    public static final float FROST_DAMAGE_PERCENT = 100.0f;
    public static final int AURA_PADDING = 6, MAX_FOUNDATION_DEPTH = 48;
    public static final int AURA_MIN_XZ = -RADIUS-AURA_PADDING, AURA_MAX_XZ = RADIUS+1+AURA_PADDING;
    public static final int AURA_MIN_Y = -AURA_PADDING, AURA_MAX_Y = HEIGHT+AURA_PADDING;
    private static final int DIAMETER = 2*RADIUS+1;
    public record Cell(int x, int y, int z) {
        public Cell add(int dx, int dy, int dz) { return new Cell(x+dx, y+dy, z+dz); }
    }
    public enum Side {
        DOWN(0,-1,0), UP(0,1,0), NORTH(0,0,-1), SOUTH(0,0,1), WEST(-1,0,0), EAST(1,0,0);
        public final int x,y,z;
        Side(int x,int y,int z) { this.x=x;this.y=y;this.z=z; }
    }
    public record Face(Cell cell, Side side) {}
    public static final Set<Cell> CELLS = makeCells();
    public static final List<Face> FACES = makeFaces(CELLS);
    public record Blueprint(Set<Cell> cells,List<Face> faces,int depth) {}
    public static final Blueprint BASE = new Blueprint(CELLS,FACES,0);

    public static final Set<Cell> FOUNDATION_COLUMNS = foundationColumns();
    private CastleGeometry() {}

    
    public static int startTick(Cell c) {
        int wave = Math.floorMod(c.x()*31 + c.z()*17 + c.x()*c.z()*3, 9);
        return Math.max(0,c.y())*12/(HEIGHT-1) + wave;
    }
    public static int landTick(Cell c) { return startTick(c)+FALL_TICKS; }
    public static boolean landed(Cell c, double age) { return age >= landTick(c); }
    public static boolean visible(Cell c, double age) { return age >= startTick(c); }
    public static double fallOffset(Cell c, double age) {
        double t = Math.max(0, Math.min(1, (age-startTick(c))/FALL_TICKS));
        return FALL_HEIGHT*(1-t*t);
    }
    public static long durationTicks(long durationMillis) {
        return durationMillis > 0 ? 1L+(durationMillis-1L)/50L : LIFETIME;
    }
    public static boolean frostPulse(long age, long lifetime) {
        return age > 0 && age <= lifetime && age % FROST_INTERVAL == 0;
    }
    
    public static boolean inside(double x,double y,double z) {
        return x >= AURA_MIN_XZ && x < AURA_MAX_XZ && z >= AURA_MIN_XZ && z < AURA_MAX_XZ
            && y >= AURA_MIN_Y && y < AURA_MAX_Y;
    }

    private static Set<Cell> foundationColumns() {
        Set<Cell> columns = new LinkedHashSet<>();
        for(Cell c:CELLS) if(c.y()==0) columns.add(c);
        for(int x=-GATE_HALF_WIDTH;x<=GATE_HALF_WIDTH;x++)
            for(int z=WALL;z<=RADIUS;z++) for(int sign:new int[]{-1,1})
                columns.add(new Cell(x,0,sign*z));
        return Collections.unmodifiableSet(columns);
    }

    public static int scanDepth(int availableDepth, IntPredicate isFullGroundAtDepth) {
        int limit=Math.max(0,Math.min(MAX_FOUNDATION_DEPTH,availableDepth));
        for(int d=1;d<=limit;d++) if(isFullGroundAtDepth.test(d)) return d;
        return limit;
    }
    private static int index(int x,int z) { return (x+RADIUS)*DIAMETER+z+RADIUS; }
    public static String encodeFoundation(IntBinaryOperator depthAt) {
        byte[] depths=new byte[DIAMETER*DIAMETER];
        for(Cell c:FOUNDATION_COLUMNS)
            depths[index(c.x(),c.z())]=(byte)Math.max(0,Math.min(MAX_FOUNDATION_DEPTH,depthAt.applyAsInt(c.x(),c.z())));
        return Base64.getEncoder().encodeToString(depths);
    }
    public static Blueprint blueprint(String encoded) {
        if(encoded==null || encoded.isEmpty()) return BASE;
        byte[] depths;
        try { depths=Base64.getDecoder().decode(encoded); } catch(IllegalArgumentException e) { return BASE; }
        if(depths.length!=DIAMETER*DIAMETER) return BASE;
        Set<Cell> cells=new LinkedHashSet<>(CELLS);
        int deepest=0;
        for(Cell c:FOUNDATION_COLUMNS) {
            int depth=Math.min(MAX_FOUNDATION_DEPTH,Byte.toUnsignedInt(depths[index(c.x(),c.z())]));
            deepest=Math.max(deepest,depth);
            for(int d=1;d<=depth;d++) cells.add(new Cell(c.x(),-d,c.z()));
        }
        if(deepest==0) return BASE;
        return new Blueprint(Collections.unmodifiableSet(cells),makeFaces(cells),deepest);
    }

    private static Set<Cell> makeCells() {
        Set<Cell> cells = new LinkedHashSet<>();

        for (int i=-WALL+2; i<=WALL-2; i++) {
            boolean gate = Math.abs(i)<=GATE_HALF_WIDTH;
            for (int t=0; t<WALL_THICKNESS; t++) {
                for (int y=0; y<WALL_BODY_HEIGHT; y++) {
                    if (!gate || y>=GATE_HEIGHT) {
                        cells.add(new Cell(i,y,-WALL-t)); cells.add(new Cell(i,y,WALL+t));
                    }
                    cells.add(new Cell(-WALL-t,y,i)); cells.add(new Cell(WALL+t,y,i));
                }
            }

            for (int sign : new int[]{-1,1}) {
                int rim=sign*(WALL+WALL_THICKNESS);
                cells.add(new Cell(i,WALL_BODY_HEIGHT-1,rim));
                cells.add(new Cell(rim,WALL_BODY_HEIGHT-1,i));
                if (Math.floorMod(i+WALL-2,4)<2) {
                    cells.add(new Cell(i,WALL_BODY_HEIGHT,rim));
                    cells.add(new Cell(rim,WALL_BODY_HEIGHT,i));
                }

                if (Math.abs(i)==5) {
                    for (int y=0;y<=WALL_BODY_HEIGHT-2;y++) {
                        cells.add(new Cell(i,y,rim)); cells.add(new Cell(rim,y,i));
                    }
                    for (int d : new int[]{-1,1}) for (int y=0;y<2;y++) {
                        cells.add(new Cell(i+d,y,rim)); cells.add(new Cell(rim,y,i+d));
                    }
                }
            }
        }

        for (int sign : new int[]{-1,1}) {
            int z=sign*RADIUS;
            for (int x : new int[]{-2,2}) for (int y=0;y<=4;y++) cells.add(new Cell(x,y,z));
            for (int x : new int[]{-1,1}) { cells.add(new Cell(x,3,z)); cells.add(new Cell(x,4,z)); cells.add(new Cell(x,5,z)); }
            cells.add(new Cell(0,3,z)); cells.add(new Cell(0,5,z));
            cells.add(new Cell(0,4,z));
        }

        for (int cx : new int[]{-WALL,WALL}) for (int cz : new int[]{-WALL,WALL}) {
            for (int dx=-2;dx<=2;dx++) for (int dz=-2;dz<=2;dz++) {
                int ax=Math.abs(dx),az=Math.abs(dz);
                boolean outer=ax==2 || az==2;
                boolean corner=ax==2 && az==2;
                boolean chamfer=ax==1 && az==1;
                for (int y=0;y<HEIGHT-1;y++) {
                    boolean fullRing=y<2 || y>=6;
                    if (fullRing ? outer || ((y==1||y==6)&&chamfer) : (outer&&!corner)||chamfer) {
                        cells.add(new Cell(cx+dx,y,cz+dz));
                    }
                }

                if (outer && (ax+az)%2==0) cells.add(new Cell(cx+dx,HEIGHT-1,cz+dz));
            }
        }
        return Collections.unmodifiableSet(cells);
    }
    private static List<Face> makeFaces(Set<Cell> cells) {
        List<Face> faces=new ArrayList<>();
        for (Cell c:cells) for (Side s:Side.values()) {
            if (!cells.contains(c.add(s.x,s.y,s.z))) faces.add(new Face(c,s));
        }
        return List.copyOf(faces);
    }
}
