package network.shortpaths;

import java.awt.*;
import java.applet.*;
import java.awt.image.*;
import java.util.*;
import java.net.*;

import myutil.*;

public class ShortPaths extends Applet
{
	NetFrame nf;

	public static void main(String[] args) {
		new AppletFrame(new ShortPaths(), 120, 100);
	}

	public void init()
	{
		setLayout(new FlowLayout(FlowLayout.LEFT));
		setFont(new Font("Courier",Font.BOLD,12));
		Color gray = new Color(153,153,153);
		setBackground(Color.gray);
		add(new Button("Go Wandering"));
	}

	public boolean action(Event evt, Object arg)
	{
		if (arg.equals("Go Wandering")) {
			nf = new NetFrame();
			nf.show();
			nf.C.hide();
			nf.c.hide();
			nf.cOk.hide();
		} else {
			return super.action(evt, arg);
		}
		return true;
	}

        public boolean handleEvent(Event evt)
        {
                if (evt.id == Event.WINDOW_DESTROY) nf.dispose();
                return super.handleEvent(evt);
        }
}

class Node
{
	int xcoord,ycoord;
	int deg;
	Arc arcs[];
	Arc parent;
	int pathlen;
	boolean finished;
	Node next;
	String name;

	public Node(String label, int x, int y)
	{
		name = new String(label);
		xcoord = x;
		ycoord = y;

		arcs  = new Arc[10];
	}
}

class Arc
{
	int time;
	Node tail;
	Node head;
	boolean treeflag;

	public Arc(Node tailnode, Node headnode)
	{
		tail = tailnode;
		head = headnode;
		head.arcs[head.deg] = this;
		head.deg++;
		//tail.arcs[tail.deg] = this;
		//tail.deg++;
	}
}

class NetFrame extends Frame
{
	NetCanvas nc;

	Label C   = new Label("Travel time on arc (a,b): ");
	Label SPACE = new Label(" ");
	TextField SEED = new TextField("",3);
	TextField M    = new TextField("7",3);
	DataField c = new DataField("0",3);
	Button cOk = new Button("Set Time");
	Choice effect;

	Node node;
	Arc arc;

	int seed=0, oseed=1;

	public NetFrame()
	{
		setLayout(new FlowLayout(FlowLayout.LEFT));
	        Color white  = new Color(192,192,192);
		setBackground(white);

		nc = new NetCanvas(this);
		nc.addnode(25,150);

		Button b1 = new Button("Generate Random Problem");
		Button b2 = new Button("Undo");
		Button b4 = new Button("Reset");
		effect = new Choice();
		effect.setFont(new Font("Helvetica", Font.BOLD, 12));
		effect.addItem("Build Network");
		effect.addItem("Edit Travel Times");
		Button b5 = new Button("Setup Dijkstra");
		Button b6 = new Button("Do Dijkstra");

		Label pu = new Label("Copyright 1997 Princeton University");

		Color gray  = new Color(153,153,153);
		b1.setBackground(gray);
		b2.setBackground(gray);
		b4.setBackground(gray);
		b5.setBackground(gray);
		b6.setBackground(gray);
		effect.setBackground(gray);
		M.setBackground(gray);
		SEED.setBackground(gray);

		c.setBackground(gray);
		cOk.setBackground(gray);

		Panel p1 = new Panel();
		p1.setLayout(new FlowLayout(FlowLayout.LEFT));
		p1.setFont(new Font("Helvetica", Font.BOLD, 12));
		p1.add(b1);
		p1.add(b2);
		p1.add(b4);
		p1.add(new Label("Nodes:"));
		p1.add(M);
		p1.add(new Label("Seed:"));
		p1.add(SEED);

		Panel p6 = new Panel();
		p6.setLayout(new FlowLayout(FlowLayout.LEFT));
		p6.setFont(new Font("Helvetica", Font.BOLD, 12));
		p6.add(new Label("Mouse's Mode:"));
		p6.add(effect);
		p6.add(b5);
		p6.add(b6);

		Panel p5 = new Panel();
		p5.setLayout(new FlowLayout(FlowLayout.LEFT));
		p5.setFont(new Font("Helvetica", Font.BOLD, 12));
		p5.add(SPACE);
		p5.add(C);
		p5.add(c);
		p5.add(cOk);

		Panel p4 = new Panel();
		p4.setLayout(new FlowLayout(FlowLayout.LEFT));
		p4.setFont(new Font("Helvetica", Font.BOLD, 12));

		Panel p2 = new Panel();
		p2.setLayout(new FlowLayout(FlowLayout.LEFT));
		p2.setFont(new Font("Helvetica", Font.BOLD, 12));

		Panel p3 = new Panel();
		p3.setLayout(new FlowLayout(FlowLayout.LEFT));
		p3.setFont(new Font("Helvetica", Font.BOLD, 12));
		p3.add(pu);

		Panel p23 = new Panel();
		p23.setLayout(new BorderLayout(0,0));
		p23.add("North",p4);
		p23.add("Center",p2);
		p23.add("South",p3);

		Panel p15 = new Panel();
		p15.setLayout(new BorderLayout(0,0));
		p15.add("North",p1);
		p15.add("Center",p6);
		p15.add("South",p5);

                Panel q = new Panel();
                q.setLayout(new BorderLayout(0,0));

                q.add("North", p15);
                q.add("Center", nc);
                q.add("South", p23);

                setLayout(new BorderLayout(10,10));
                add("West", q);

		resize(550,570);
	}

        public boolean handleEvent(Event evt)
        {
                if (evt.id == Event.WINDOW_DESTROY) dispose();
                return super.handleEvent(evt);
        }

        public boolean action(Event evt, Object arg)
        {
		if (arg.equals("Undo")) {
                        nc.Undo();
                } else
		if (arg.equals("Reset")) {
                        nc.reset();
                } else
		if (arg.equals("Generate Random Problem")) {
			if (!SEED.getText().equals("")) {
			  seed = Integer.valueOf(SEED.getText()).intValue();
			  if (seed != oseed) {nc.setSeed(seed); oseed=seed;}
			}
			int m = Integer.valueOf(M.getText()).intValue();
                        nc.genrand(m);
		} else
		if (arg.equals("Setup Dijkstra")) {
			nc.dijkstra();
                } else
		if (arg.equals("Do Dijkstra")) {
			nc.pivot();
                } else
		if (arg.equals("Set Time")) {
			int newtime = c.fromDataField();
			c.disable();
			c.hide();
			C.hide();
			cOk.hide();
			nc.newTime(arc, newtime);
		}
		if (evt.target instanceof Choice) {
		    Choice source = (Choice) evt.target;
		    if (source == effect) {
		      String eff = effect.getSelectedItem();
		      if (!eff.equals("Edit Travel Times")) {
				c.disable();
				c.hide();
				C.hide();
				cOk.hide();
		      }

		      if (eff.equals("Build Network")) {
				nc.setEffect(nc.BUILD);
		      } else if (eff.equals("Edit Travel Times")) {
				nc.setEffect(nc.EDIT);
		      }
			nc.repaint();
		    }
                } else
		    return super.action(evt,arg);
                return true;
        }

	public void editArc(Arc a)
	{
		c.enable();
		c.show();
		C.show();
		cOk.show();

		arc = a;
		C.setText(
			"Travel time on arc ("+
			arc.tail.name +","+ arc.head.name+"): "
			);
	}
}

class DataField extends TextField
{
        public int x;

        public DataField(String label, int width)
        {
                super(label, width);
                x = Integer.valueOf(label).intValue();
        }

        public int toDataField(int t)
        {
                x = t;

                setText( ""+t );

                return t;
        }

        public int fromDataField()
        {
                return x;
        }

        public boolean lostFocus(Event e, Object w)
        {
		int i, n;
		double num, den;
		String s = new String(getText());

		x = Integer.valueOf(s).intValue();

		/*
		String text = "Rehighlight";
		Event evt = new Event(this, Event.ACTION_EVENT, (Object)text);
		deliverEvent(evt);
		*/
                return super.lostFocus(e,w);
        }

        public boolean gotFocus(Event e, Object w)
        {
		selectAll();
                return super.gotFocus(e,w);
        }
}

class NetCanvas extends Canvas
{
	NetFrame nf;
	int effect = BUILD;
	Arc entering, leaving;
	Arc editarc;
	Random r = new Random();

	int bigm;
	Node startnode=null, endnode=null;

	public NetCanvas(NetFrame nf)
	{
		this.nf = nf;
	        startnode = new Node("A",0,0);
		endnode = null;

		setFont(new Font("Helvetica",Font.BOLD,12));

		resize(530,300);
	}

	Node otherNode(Arc arc, Node node)
	{
	    return arc.head == node ? arc.tail : arc.head;
	}

	public void genrand(int M)
	{
		if (effect == BUILD) {
			genRandTopology(M);
		} else
		if (effect == EDIT) {
			genRandData();
		}
	}

	public void genRandTopology(int M)
	{
		int i, i0;
		int x,y,x0,y0;
		double rad, theta;

		int w = this.size().width;
		int h = this.size().height;

		reset();

		rad = (w+h)/8.0;

		for (i=1; i<M; i++) {
			i0 = (int) (i*r.nextDouble());

			x0 = nodes[i0].xcoord;
			y0 = nodes[i0].ycoord;
			theta = 2*Math.PI*r.nextDouble();
			x = (int) (x0 + rad*Math.cos(theta));
			y = (int) (y0 + rad*Math.sin(theta));

			if (x<0.1*w || x>=0.9*w || y<0.1*h || y >= 0.9*h) {
				i--;
				continue;
			}
			boolean addit=true;
			for (int ii=0; ii<m; ii++) {
			    double x1, y1, dist;
			    x1 = nodes[ii].xcoord;
			    y1 = nodes[ii].ycoord;
			    dist = Math.sqrt((x1-x)*(x1-x)+(y1-y)*(y1-y));
			    if (dist < rad/2) {addit=false; break;}
			}
			addit = addit && planar(x0,y0,x,y)
				      && !grazing(x0,y0,x,y);
			if (!addit) {i--; continue;}

			addnode(x,y);
			if (r.nextDouble() < 0.5) {
				addarc(nodes[i0],nodes[i ]);
				addarc(nodes[i ],nodes[i0]);
			} else {
				addarc(nodes[i ],nodes[i0]);
			}
			nodes[i ].parent = arcs[n-1];
		}

		for (i0=0; i0<m; i0++) {
		    for (i=i0+1; i<m; i++) {
			x0 = nodes[i0].xcoord;
			y0 = nodes[i0].ycoord;
			x  = nodes[i ].xcoord;
			y  = nodes[i ].ycoord;
			double dist = Math.sqrt((x0-x)*(x0-x)+(y0-y)*(y0-y));
			boolean addit = planar(x0,y0,x,y)
				     && !grazing(x0,y0,x,y);
			if (addit) {
			    if (r.nextDouble() < 0.5) {
				addarc(nodes[i0],nodes[i ]);
				addarc(nodes[i ],nodes[i0]);
			    } else {
				addarc(nodes[i ],nodes[i0]);
			    }
			}
		    }
		}

		listlen = 0;
		for (i=0; i<100; i++) doList[i] = null;

		firstclick = true;
		arrowCursor();
	}

	public void genRandData()
	{
		int i, j;

		resetData();

		for (j=0; j<n; j++) {
			double speed = 5*r.nextDouble() + 3;
			arcs[j].time = (int) (speed*length(arcs[j])/50);
		}

		listlen = 0;
		for (i=0; i<100; i++) doList[i] = null;

		firstclick = true;
		arrowCursor();

		repaint();
	}

	double length(Arc arc)
	{
		double xdiff = arc.head.xcoord - arc.tail.xcoord;
		double ydiff = arc.head.ycoord - arc.tail.ycoord;

		return Math.sqrt(xdiff*xdiff + ydiff*ydiff);
	}

	void arrowCursor()
	{
		nf.setCursor(nf.DEFAULT_CURSOR);
	}

	void crosshairCursor()
	{
		nf.setCursor(nf.CROSSHAIR_CURSOR);
	}

	boolean planar(int x0, int y0, int x1, int y1)
	{
		boolean planar = true;

		for (int j=0; j<n; j++) {
		    double a11, a12, a21, a22, b1, b2, s, t, det;
		    a11 = arcs[j].tail.ycoord - arcs[j].head.ycoord;
		    a12 = arcs[j].head.xcoord - arcs[j].tail.xcoord;
		    a21 = y0 - y1;
		    a22 = x1 - x0;
		    b1  = x1 - arcs[j].head.xcoord;
		    b2  = y1 - arcs[j].head.ycoord;
		    det = a11*a22 - a21*a12;
		    if (Math.abs(det) < 1.0e-6) { planar=false; break; }
		    s   = (a11*b1 + a12*b2)/det;
		    t   = (a21*b1 + a22*b2)/det;
		    if (EPS<s && s<1-EPS && EPS<t && t<1-EPS) {
			planar = false;
			break;
		    }
		}

		return planar;
	}

	boolean grazing(int x0, int y0, int x1, int y1)
	{
		boolean grazing = false;

		for (int i=0; i<m; i++) {
		    double ax, ay, bx, by, lena, lenb;
		    ax = x0 - nodes[i].xcoord;
		    ay = y0 - nodes[i].ycoord;
		    bx = x1 - nodes[i].xcoord;
		    by = y1 - nodes[i].ycoord;
		    lena = Math.sqrt(ax*ax+ay*ay);
		    lenb = Math.sqrt(bx*bx+by*by);
		    if (lena < EPS || lenb < EPS) { continue; }

		    double angle = (ax*bx + ay*by)/(lena*lenb);
		    if (angle < -0.8) { grazing = true; break; }
		}

		return grazing;
	}

	public void reset()
	{
		int i,j;

		resetData();

		if (effect == BUILD) {
		    for (i=0; i<m; i++) {
			nodes[i].deg = 0;
		    }
		    for (j=0; j<n; j++) {
			arcs[j].treeflag = false;
		    }
		    m = 1;
		    n = 0;
		}
		repaint();
	}

	public void resetData()
	{
		int i,j;

		for (i=0; i<m; i++) {
			nodes[i].pathlen = 0;
			nodes[i].parent = null;
			nodes[i].finished = false;
		}
		for (j=0; j<n; j++) {
			arcs[j].time = 0;
			arcs[j].treeflag = false;
		}
		repaint();

		listlen = 0;
		for (i=0; i<100; i++) doList[i] = null;
	}

	public void Undo()
	{
		if (listlen > 0) { listlen--; } else { listlen = 99; }
		if (doList[listlen] == null) { return; }

		int     modifiers  = doList[listlen].modifiers;
		int     clickcount = doList[listlen].clickcount;
		int     current    = doList[listlen].current;
		int     effect     = doList[listlen].effect;
		int     oldval     = doList[listlen].oldval;
		boolean firstclick = doList[listlen].firstclick;

		if (!firstclick) return;

		if (effect == BUILD) {
		    if (current < 0) {
			crosshairCursor();
			curhead = m-1;
			deletenode = true;
		    } else
		    if (current >= 0 && current < m) {
			crosshairCursor();
			curhead = current;
			deletenode = false;
		    }

		    if (listlen > 0) { listlen--; } else { listlen = 99; }
		    if (doList[listlen] == null) { return; }

		    modifiers  = doList[listlen].modifiers;
		    clickcount = doList[listlen].clickcount;
		    current    = doList[listlen].current;
		    effect     = doList[listlen].effect;
		    oldval     = doList[listlen].oldval;
		    firstclick = doList[listlen].firstclick;

		    if (current >= 0 && current < m && !firstclick) {
			if (deletenode) {
			    nodes[curhead].parent = null;
			}
			delarc();
			if (deletenode) delnode();
			arrowCursor();
		    } else {
			if (listlen < 99) { listlen++; } else { listlen = 0; }
		    }
		} else
		if (effect == EDIT) {
		    if (current >= m) {
			newTime(arcs[current-m], oldval);
		    }
		}
	}

	public boolean action(Event e, Object arg)
	{
		return super.action(e,arg);
	}

	public boolean handleEvent(Event evt)
	{
		if (evt.id == evt.MOUSE_DOWN) {
			mouse_Clicked(evt);
			return true;
		} else
		if (evt.id == evt.MOUSE_DRAG) {
			mouse_Dragged(evt);
			return true;
		} else
		return super.handleEvent(evt);
	}

	void newTime(Arc arc, int newtime)
	{
		int delta = newtime - arc.time;
		arc.time = newtime;
		editarc = null;
		repaint();
	}

	void setSeed(int seed)
	{
		r.setSeed(seed);
	}

	void setEffect(int e)
	{
		effect = e;
		firstclick = true;
		arrowCursor();
		leaving = null;
		entering = null;
		editarc  = null;
	}

	public void update(Graphics g)
	{
		paint(g);
	}

	public void paint (Graphics g)
	{
		int i, j;
		int tx, ty, hx, hy;
		int ax, ay, dx, dy;
		double len;
		String str;

                int width = this.size().width;
                int height = this.size().height;

		if (width > bufferwidth || height > bufferheight) {
			bufferwidth  = width;
			bufferheight = height;

			bufferedImage = createImage(width, height);
			bg = bufferedImage.getGraphics();
			bg.setFont(new Font("Helvetica",Font.BOLD,12));
		}

		bg.setColor(ltgray);
                bg.fillRect(0,0,width,height);

		bg.setColor(gray);
		for (j=0; j<n; j++) {
			if (arcs[j].treeflag == false) {
				drawArcLine(arcs[j]);
			}
		}

		bg.setColor(yellow);
		for (i=0; i<m; i++) {
			if (nodes[i].parent != null) {
				drawArcLine(nodes[i].parent);
			}
		}

		bg.setColor(red);
		for (j=0; j<n; j++) {
			if (arcs[j].treeflag == true) {
				drawArcLine(arcs[j]);
			}
		}

		for (j=0; j<n; j++) {
			tx = arcs[j].tail.xcoord;
			ty = arcs[j].tail.ycoord;
			hx = arcs[j].head.xcoord;
			hy = arcs[j].head.ycoord;
			dx = hx-tx;
			dy = hy-ty;
			len = Math.sqrt(dx*dx + dy*dy);
			dx = (int)(RADIUS*dx/len);
			dy = (int)(RADIUS*dy/len);
			tx += dx;
			ty += dy;
			hx -= dx;
			hy -= dy;

			ax = (int)(0.7*hx + 0.3*tx);
			ay = (int)(0.7*hy + 0.3*ty);

			str = ""+arcs[j].time;
			bg.setColor(black);
			int w = bg.getFontMetrics().stringWidth(str);
			int h = bg.getFontMetrics().getHeight();
			bg.drawString(str, ax - w/2, ay - h/2);
		}

		for (i=0; i<m; i++) {
			if (nodes[i].finished) {
			   bg.setColor(red);
			} else {
			   bg.setColor(gray);
			}
			bg.fillArc(nodes[i].xcoord - RADIUS,
				  nodes[i].ycoord - RADIUS,
				  2*RADIUS, 2*RADIUS, 0, 360);
		}
		for (i=0; i<m; i++) {
			bg.setColor(black);
			ax = nodes[i].xcoord;
			ay = nodes[i].ycoord;

			int w = bg.getFontMetrics().stringWidth(nodes[i].name);
			int h = bg.getFontMetrics().getHeight();
			bg.drawString(nodes[i].name, ax - w/2, ay + h/3);

			if (nodes[i].pathlen < bigm) {
			    if (nodes[i].finished) {
				bg.setColor(red);
			    } else {
				bg.setColor(yellow);
			    }
			    ax = nodes[i].xcoord;
			    ay = nodes[i].ycoord + RADIUS;

			    String s = "" + nodes[i].pathlen;
			    w = bg.getFontMetrics().stringWidth(s);
			    h = bg.getFontMetrics().getHeight();
			    bg.drawString(s, ax - w/2, ay - 2*RADIUS);
			}
		}

		g.drawImage(bufferedImage, 0, 0, null);
	}

	void drawArcLine(Arc arc)
	{
		int tx, ty, hx, hy;
		int ax, ay, dx, dy;
		double len;

		tx = arc.tail.xcoord;
		ty = arc.tail.ycoord;
		hx = arc.head.xcoord;
		hy = arc.head.ycoord;
		dx = hx-tx;
		dy = hy-ty;
		len = Math.sqrt(dx*dx + dy*dy);
		dx = (int)(RADIUS*dx/len);
		dy = (int)(RADIUS*dy/len);
		tx += dx;
		ty += dy;
		hx -= dx;
		hy -= dy;

		ax = (int)(0.7*hx + 0.3*tx);
		ay = (int)(0.7*hy + 0.3*ty);

		Polygon fp = new Polygon();
		fp.addPoint(ax+dx,ay+dy);
		dx /= 2;
		dy /= 2;
		fp.addPoint(ax-dy,ay+dx);
		fp.addPoint(ax+dy,ay-dx);
		bg.fillPolygon(fp);

		bg.drawLine(tx, ty, hx, hy);
	}

	public int find( int x, int y )
	{
		int i, j;

		for (i=0; i<m; i++) {
			if (
			    nodes[i].xcoord - RADIUS <= x &&
			    nodes[i].ycoord - RADIUS <= y &&
			    x <= nodes[i].xcoord + RADIUS &&
			    y <= nodes[i].ycoord + RADIUS
			    ) { return i; }
		}

		for (j=0; j<n; j++) {
			int tx = arcs[j].tail.xcoord;
			int ty = arcs[j].tail.ycoord;
			int hx = arcs[j].head.xcoord;
			int hy = arcs[j].head.ycoord;
			double dx = tx-x;
			double dy = ty-y;
			double len = Math.sqrt(dx*dx + dy*dy);
			dx /= len;
			dy /= len;
			double ex = hx-x;
			double ey = hy-y;
			len = Math.sqrt(ex*ex + ey*ey);
			ex /= len;
			ey /= len;

			if (
			    dx*ex + dy*ey < -0.98
			    ) { return m+j; }
		}

		return -1;
	}

	public void addnode(int x, int y)
	{
		if (m < MAXNNODES) {
			nodes[m] = new Node(""+(char)('a'+m), x, y);
			m++;
			repaint();
		}
	}

        public void delnode()
        {
                if (m > 0) {
                        m--;
                        repaint();
                }
        }

	public void addarc(Node tail, Node head)
	{
		if (n < MAXNARCS) {
			arcs[n] = new Arc(tail, head);
			n++;
			repaint();
		}
	}

        public void delarc()
        {
		Node tail, head;
                if (n > 0) {
                        n--;
			tail = arcs[n].tail;
			head = arcs[n].head;

                        //tail.deg--;
                        //tail.arcs[tail.deg] = null;
                        head.deg--;
                        head.arcs[head.deg] = null;
                        repaint();
                }
        }

	public void mouse_Clicked(Event evt)
	{
	    int oldval = 0;

	    int x = evt.x;
	    int y = evt.y;

	    int modifiers = evt.modifiers;
	    int clickCount = evt.clickCount;

	    if ( (modifiers & evt.CTRL_MASK) != 0 ||
		     clickCount >= 2 ) {
			Graphics g = getGraphics();
			bg.drawString("Yikes", x, y);
			firstclick = true;
			arrowCursor();
			return;
	    }

	    current = find(x,y);
	    if (effect == BUILD) {
		if (current < 0 && !firstclick) {
			int curhead = m;
			firstclick = true;
			arrowCursor();
			/* add a node, and a tree arc */
			addnode(x,y);
		        if ((modifiers & evt.SHIFT_MASK) == 0 ) {
				addarc(nodes[curtail],nodes[curhead]);
				addarc(nodes[curhead],nodes[curtail]);
			} else {  // tail is head here
				addarc(nodes[curhead],nodes[curtail]);
			}
			nodes[curhead].parent = arcs[n-1];
		} else
		if (current >= 0 && current < m && firstclick) {
			firstclick = false;
			crosshairCursor();
			/* save as tail node */
			curtail = current;
		} else
		if (current >= 0 && current < m &&
				current != curtail && !firstclick) {
		    int j;
		    Node tail, head;
		    tail = nodes[curtail];
		    head = nodes[current];
		    for (j=0; j<n; j++) {
			if (arcs[j].tail==tail && arcs[j].head==head) break;
			if (arcs[j].tail==head && arcs[j].head==tail) break;
		    }
		    if (j == n) {
			firstclick = true;
			arrowCursor();
			/* add an arc from tail node to this node */
		        if ((modifiers & evt.SHIFT_MASK) == 0 ) {
				addarc(nodes[curtail],nodes[current]);
				addarc(nodes[current],nodes[curtail]);
			} else {
				addarc(nodes[current],nodes[curtail]);
			}
		    }
		}
	    } else
	    if (effect == EDIT) {
		if (current >= m) {
			editarc = arcs[ current-m ];
			oldval = editarc.time;
			nf.editArc(editarc);
			repaint();
		}
	    }

            doList[listlen] = new Undo(x, y, modifiers, clickCount, current,                                           effect, oldval, firstclick);
            if (listlen < 99) { listlen++; } else { listlen = 0; }

	}

	public void mouse_Dragged(Event evt)
	{
		int x = evt.x;
		int y = evt.y;

		if (current >= 0 && current < m) {
			nodes[current].xcoord = x;
			nodes[current].ycoord = y;
			firstclick = true;
			arrowCursor();
			repaint();
		}
	}

	void dijkstra()
	{
	    int i, j, k;

	    Node root=nodes[0];
	    //Arc dummyarc;

	    /******************************************************
	    * Compute Bigm.
	    ******************************************************/

	    bigm = 0;
	    for (j=0; j<n; j++) {
		bigm += arcs[j].time;
	    }

	    /******************************************************
	    * Reset tree to empty tree.
	    ******************************************************/

	    for (j=0; j<n; j++) {
		arcs[j].treeflag = false;
	    }

	    /******************************************************
	    * Set up linked list of unfinished nodes
	    ******************************************************/

	    startnode.next = nodes[1];
	    endnode = nodes[m];
	    for (i=0; i<m; i++) {
		nodes[i].next = nodes[i+1];
	    }

	    /******************************************************
	    * Initialize parent field of node class
	    ******************************************************/

	    for (i=0; i<m; i++) {
		nodes[i].parent = null;
	    }
	    //root.parent = dummyarc;
	    for (k=0; k<root.deg; k++) {
		root.arcs[k].tail.parent = root.arcs[k];
	    }

	    /******************************************************
	    * Initialize finished marker.
	    ******************************************************/

	    root.finished = true;
	    for (i=1; i<m; i++) {
		nodes[i].finished = false;
	    }

	    /******************************************************
	    * Initialize array of path_lengths.
	    ******************************************************/

	    for (i=0; i<m; i++) {
	       nodes[i].pathlen = bigm;
	    }
	    root.pathlen = 0;
	    for (k=0; k<root.deg; k++) {
	       root.arcs[k].tail.pathlen = root.arcs[k].time;
	    }

	    repaint();
	}

	void pivot()
	{
	    int k;

	    Node prevnode, node, thenode=null, theprev=null;

	    // endnode = nodes[m];

	    if (startnode.next != endnode) {

	        /**************************************************
	        * Loop thru unfinished nodes to find node with
		* smallest pathlen.  A heap would be more efficient
		* here.
	        **************************************************/

		int min_path_len = bigm;

		for (prevnode = startnode, node=startnode.next;
		     node != endnode;
		     prevnode = node, node = node.next) {
		    if ( node.pathlen < min_path_len ) {
			thenode = node;
			theprev = prevnode;
			min_path_len = node.pathlen;
		    }
		}

		if ( min_path_len == bigm ) return;

	        /**************************************************
	        * Finish thenode
	        **************************************************/

		theprev.next = thenode.next;
		thenode.finished = true;

	        /**************************************************
	        * Update pathlen and parent for unfinished neighbors
		* of thenode.
	        **************************************************/

		for (k=0; k<thenode.deg; k++) {
		    Node nbr = thenode.arcs[k].tail;
		    if ( nbr.finished == false ) {
			int new_length = thenode.pathlen + thenode.arcs[k].time;
			if ( new_length < nbr.pathlen ) {
			    nbr.pathlen = new_length;
			    nbr.parent = thenode.arcs[k];
			}
		    }
		}

	        /**************************************************
	        * Add arc to tree.
	        **************************************************/

		thenode.parent.treeflag = true;

	    }

	    repaint();
	}

	private static final int RADIUS = 10;
	private static final int MAXNNODES = 20;
	private static final int MAXNARCS = 100;
	private static final boolean BADTREE = true;
	private static final double EPS = 1.0e-4;
	private Node[] nodes = new Node [MAXNNODES];
	private Arc[]  arcs  = new Arc  [MAXNARCS];
	private Arc[]  cycle = new Arc  [MAXNARCS+1];
	private Undo[] doList = new Undo[100];
	private int listlen = 0;
	private int m = 0;	// number of nodes
	private int n = 0;	// number of arcs
	private int current = -1;
	private int curtail = -1;
	private int curhead=-1;
	private boolean deletenode=false;

	private boolean firstclick = true;
	private Color gray   = new Color(153,153,153);
	private Color red    = new Color(255,0,0);
	private Color pink   = new Color(255,0,255);
	private Color black  = new Color(0,0,0);
	private Color yellow = new Color(0,0,255);
	private Color ltgray = new Color(192,192,192);
	private Color white  = new Color(255,255,255);

	public static final int BUILD = 0;
	public static final int EDIT  = 1;

	private int bufferwidth  = 0;
	private int bufferheight = 0;
	private Graphics bg;
	private Image bufferedImage;
}

class Undo
{
	int x, y, modifiers, clickcount, current, effect, oldval;
	boolean firstclick;

	public Undo(int xx, int yy, int mm, int ccl, int ccu, int ee,
			int oo, boolean ff)
	{
		x = xx; y = yy; modifiers = mm; clickcount = ccl;
		current = ccu; effect = ee; oldval = oo; firstclick = ff;
	}
}
