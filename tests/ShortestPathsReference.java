package network.shortpaths;

import java.lang.reflect.Field;
import java.util.StringJoiner;

/** Exercises the actual NetCanvas algorithms with its painting and frame effects disabled. */
public final class ShortestPathsReference extends NetCanvas {
    ShortestPathsReference() { super(null); }
    @Override void arrowCursor() {}
    @Override public void repaint() {}

    private Object get(String name) throws Exception {
        Field field = NetCanvas.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(this);
    }

    private void snapshot() throws Exception {
        Node[] nodes = (Node[]) get("nodes");
        Arc[] arcs = (Arc[]) get("arcs");
        StringJoiner cells = new StringJoiner(";");
        for (int i = 0; i < (int) get("m"); i++) {
            Node node = nodes[i];
            int parent = -1;
            for (int j = 0; j < (int) get("n"); j++) {
                if (arcs[j] == node.parent) parent = j;
            }
            cells.add(node.xcoord + "," + node.ycoord + "," + node.pathlen + ","
                + (node.finished ? 1 : 0) + "," + parent);
        }
        System.out.println(cells);
        cells = new StringJoiner(";");
        for (int j = 0; j < (int) get("n"); j++) {
            Arc arc = arcs[j];
            cells.add((arc.tail.name.charAt(0) - 'a') + "," + (arc.head.name.charAt(0) - 'a')
                + "," + arc.time + "," + (arc.treeflag ? 1 : 0));
        }
        System.out.println(cells);
    }

    public static void main(String[] args) throws Exception {
        ShortestPathsReference canvas = new ShortestPathsReference();
        canvas.addnode(25, 150);
        if (args[0].equals("random")) {
            canvas.setSeed(Integer.parseInt(args[1]));
            canvas.genRandTopology(Integer.parseInt(args[2]));
            canvas.genRandData();
        } else {
            for (int i = 1; i <= 4; i++) canvas.addnode(50 + 40*i, 90);
            Node[] nodes = (Node[]) canvas.get("nodes");
            int[][] weights = args[0].equals("sentinel")
                ? new int[][]{{1,0,4}, {2,1,0}}
                : new int[][]{{1,0,3}, {2,0,3}, {3,1,5}, {3,2,2}, {4,3,1}, {0,4,99}};
            for (int[] edge : weights) {
                canvas.addarc(nodes[edge[0]], nodes[edge[1]]);
                Arc[] arcs = (Arc[]) canvas.get("arcs");
                arcs[(int) canvas.get("n") - 1].time = edge[2];
            }
        }
        canvas.dijkstra();
        int count = (int) canvas.get("m");
        for (int step = 0; step <= count; step++) {
            canvas.snapshot();
            canvas.pivot();
        }
    }
}
