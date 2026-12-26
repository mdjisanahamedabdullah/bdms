package com.bdms.util;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Procedural Vector Icons rendered with Java2D.
 * Guarantees zero missing-asset errors, high-DPI scalability, and color flexibility.
 */
public class IconUtils {

    /**
     * Creates a Blood Drop icon.
     */
    public static Icon getBloodDropIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.RED_ACCENT);

                GeneralPath drop = new GeneralPath();
                float cx = x + size / 2.0f;
                float topY = y + 2.0f;
                float bottomY = y + size - 2.0f;
                float width = size * 0.75f;

                drop.moveTo(cx, topY);
                // Curve down to right
                drop.curveTo(cx + width / 2.0f, topY + size * 0.45f,
                             cx + width / 2.0f, bottomY,
                             cx, bottomY);
                // Curve up from left
                drop.curveTo(cx - width / 2.0f, bottomY,
                             cx - width / 2.0f, topY + size * 0.45f,
                             cx, topY);
                drop.closePath();

                g2.fill(drop);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Search magnifying glass icon.
     */
    public static Icon getSearchIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GRAY_MUTED);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int radius = size / 2 - 2;
                int cx = x + 3;
                int cy = y + 3;
                g2.drawOval(cx, cy, radius, radius);

                // Handle
                int hx1 = cx + (int) (radius * 0.85);
                int hy1 = cy + (int) (radius * 0.85);
                int hx2 = x + size - 3;
                int hy2 = y + size - 3;
                g2.drawLine(hx1, hy1, hx2, hy2);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Plus / Add icon.
     */
    public static Icon getAddIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : Color.WHITE);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int pad = size / 4;
                g2.drawLine(x + pad, y + size / 2, x + size - pad, y + size / 2);
                g2.drawLine(x + size / 2, y + pad, x + size / 2, y + size - pad);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Refresh circular arrow icon.
     */
    public static Icon getRefreshIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.BLUE_INFO);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int pad = 3;
                g2.drawArc(x + pad, y + pad, size - pad * 2, size - pad * 2, 45, 270);
                // Arrow head
                g2.drawLine(x + size - pad, y + pad + 2, x + size - pad, y + pad + 7);
                g2.drawLine(x + size - pad, y + pad + 2, x + size - pad - 5, y + pad + 2);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Warning triangle / Alert icon.
     */
    public static Icon getAlertIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.ORANGE_WARNING);

                GeneralPath triangle = new GeneralPath();
                triangle.moveTo(x + size / 2.0f, y + 2.0f);
                triangle.lineTo(x + size - 2.0f, y + size - 2.0f);
                triangle.lineTo(x + 2.0f, y + size - 2.0f);
                triangle.closePath();
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(triangle);

                // Exclamation mark
                g2.drawLine(x + size / 2, y + size / 3, x + size / 2, y + (int)(size * 0.62f));
                g2.fillOval(x + size / 2 - 1, y + size - 5, 2, 2);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Checkmark icon.
     */
    public static Icon getCheckIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GREEN_SUCCESS);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                g2.drawLine(x + 3, y + size / 2, x + size / 2 - 1, y + size - 4);
                g2.drawLine(x + size / 2 - 1, y + size - 4, x + size - 3, y + 4);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Delete / Trash icon.
     */
    public static Icon getTrashIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.RED_PRIMARY);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // Lid
                g2.drawLine(x + 3, y + 4, x + size - 3, y + 4);
                g2.drawLine(x + size / 2 - 2, y + 2, x + size / 2 + 2, y + 2);

                // Body
                g2.drawRect(x + 4, y + 5, size - 8, size - 8);
                // Lines inside
                g2.drawLine(x + size / 2 - 2, y + 8, x + size / 2 - 2, y + size - 6);
                g2.drawLine(x + size / 2 + 2, y + 8, x + size / 2 + 2, y + size - 6);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * GPS Location Pin icon.
     */
    public static Icon getLocationPinIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.RED_PRIMARY);

                GeneralPath pin = new GeneralPath();
                float cx = x + size / 2.0f;
                float r = size * 0.35f;
                float headY = y + r + 1.0f;

                pin.moveTo(cx, y + size - 2.0f);
                pin.curveTo(cx - r, headY + r * 0.6f, cx - r, headY - r, cx, headY - r);
                pin.curveTo(cx + r, headY - r, cx + r, headY + r * 0.6f, cx, y + size - 2.0f);
                pin.closePath();
                g2.fill(pin);

                // Center hole
                g2.setColor(Color.WHITE);
                int innerR = Math.max(2, (int) (r * 0.45f));
                g2.fillOval((int) cx - innerR, (int) headY - innerR, innerR * 2, innerR * 2);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Map icon.
     */
    public static Icon getMapIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.BLUE_INFO);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int pad = 2;
                int w = size - pad * 2;
                int h = size - pad * 2;
                int colW = w / 3;

                // Left fold
                g2.drawLine(x + pad, y + pad + 3, x + pad + colW, y + pad);
                g2.drawLine(x + pad + colW, y + pad, x + pad + colW * 2, y + pad + 3);
                g2.drawLine(x + pad + colW * 2, y + pad + 3, x + pad + w, y + pad);

                // Bottom fold
                g2.drawLine(x + pad, y + pad + h, x + pad + colW, y + pad + h - 3);
                g2.drawLine(x + pad + colW, y + pad + h - 3, x + pad + colW * 2, y + pad + h);
                g2.drawLine(x + pad + colW * 2, y + pad + h, x + pad + w, y + pad + h - 3);

                // Vertical edges
                g2.drawLine(x + pad, y + pad + 3, x + pad, y + pad + h);
                g2.drawLine(x + pad + colW, y + pad, x + pad + colW, y + pad + h - 3);
                g2.drawLine(x + pad + colW * 2, y + pad + 3, x + pad + colW * 2, y + pad + h);
                g2.drawLine(x + pad + w, y + pad, x + pad + w, y + pad + h - 3);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Telephone handset icon.
     */
    public static Icon getPhoneIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GREEN_SUCCESS);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // Stylized receiver
                int pad = 3;
                g2.drawArc(x + pad, y + pad, size - pad * 2, size - pad * 2, 100, 160);
                g2.fillOval(x + pad, y + pad + 1, 4, 6);
                g2.fillOval(x + size / 2 - 2, y + size - pad - 6, 6, 4);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Download Arrow icon.
     */
    public static Icon getDownloadIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : Color.WHITE);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int cx = x + size / 2;
                // Vertical arrow stem
                g2.drawLine(cx, y + 2, cx, y + size - 6);
                // Arrowhead
                g2.drawLine(cx - 4, y + size - 10, cx, y + size - 6);
                g2.drawLine(cx + 4, y + size - 10, cx, y + size - 6);
                // Bottom tray
                g2.drawLine(x + 3, y + size - 2, x + size - 3, y + size - 2);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * ID Card / Pass icon.
     */
    public static Icon getCardIdIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.RED_PRIMARY);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // Card outline
                g2.drawRoundRect(x + 2, y + 3, size - 4, size - 6, 4, 4);
                // Photo box
                g2.drawRect(x + 5, y + 6, 5, 5);
                // Text lines
                g2.drawLine(x + 12, y + 7, x + size - 5, y + 7);
                g2.drawLine(x + 12, y + 10, x + size - 5, y + 10);
                g2.drawLine(x + 5, y + 13, x + size - 5, y + 13);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Edit / Pencil icon.
     */
    public static Icon getEditIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.BLUE_INFO);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // Diagonal pencil
                g2.drawLine(x + 4, y + size - 4, x + size - 5, y + 5);
                g2.drawLine(x + 2, y + size - 2, x + 5, y + size - 2);
                g2.drawLine(x + 2, y + size - 2, x + 2, y + size - 5);

                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }
            @Override
            public int getIconHeight() { return size; }
        };
    }

    /**
     * Modern BDMS Application Brand Logo as BufferedImage (for JFrame icon & packaging).
     */
    public static BufferedImage getAppLogoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        float pad = size * 0.04f;
        float box = size - pad * 2;
        float arc = size * 0.24f;

        // Deep crimson medical gradient squircle
        GradientPaint gp = new GradientPaint(
                0, 0, new Color(220, 38, 38),
                size, size, new Color(153, 27, 27)
        );
        g2.setPaint(gp);
        g2.fill(new RoundRectangle2D.Float(pad, pad, box, box, arc, arc));

        // Subtle inner highlight border
        g2.setColor(new Color(255, 255, 255, 55));
        g2.setStroke(new BasicStroke(Math.max(1.2f, size * 0.03f)));
        g2.draw(new RoundRectangle2D.Float(pad + 1, pad + 1, box - 2, box - 2, arc, arc));

        // Crisp white blood drop silhouette
        float cx = size / 2.0f;
        float topY = size * 0.18f;
        float botY = size * 0.82f;
        float dropW = size * 0.48f;
        GeneralPath drop = new GeneralPath();
        drop.moveTo(cx, topY);
        drop.curveTo(cx + dropW * 0.62f, topY + (botY - topY) * 0.44f,
                cx + dropW * 0.56f, botY,
                cx, botY);
        drop.curveTo(cx - dropW * 0.56f, botY,
                cx - dropW * 0.62f, topY + (botY - topY) * 0.44f,
                cx, topY);
        drop.closePath();
        g2.setColor(Color.WHITE);
        g2.fill(drop);

        // Medical cross inside the drop
        g2.setColor(new Color(185, 28, 28));
        float crossCenterY = size * 0.57f;
        float armLen = size * 0.17f;
        float armThick = Math.max(2.0f, size * 0.065f);
        g2.fill(new RoundRectangle2D.Float(cx - armThick / 2f, crossCenterY - armLen / 2f, armThick, armLen, 2, 2));
        g2.fill(new RoundRectangle2D.Float(cx - armLen / 2f, crossCenterY - armThick / 2f, armLen, armThick, 2, 2));

        g2.dispose();
        return img;
    }

    public static Icon getAppLogoIcon(int size) {
        return new ImageIcon(getAppLogoImage(size));
    }

    /**
     * 4-tile Dashboard grid icon.
     */
    public static Icon getDashboardIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GRAY_MUTED);
                int gap = Math.max(2, size / 7);
                int pad = 2;
                int cell = (size - pad * 2 - gap) / 2;
                g2.fillRoundRect(x + pad, y + pad, cell, cell, 3, 3);
                g2.fillRoundRect(x + pad + cell + gap, y + pad, cell, cell, 3, 3);
                g2.fillRoundRect(x + pad, y + pad + cell + gap, cell, cell, 3, 3);
                g2.fillRoundRect(x + pad + cell + gap, y + pad + cell + gap, cell, cell, 3, 3);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Concentric Radar / Target icon.
     */
    public static Icon getRadarIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.BLUE_INFO);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int pad = 2;
                g2.drawOval(x + pad, y + pad, size - pad * 2, size - pad * 2);
                int mid = size / 4;
                g2.drawOval(x + mid, y + mid, size - mid * 2, size - mid * 2);
                g2.fillOval(x + size / 2 - 2, y + size / 2 - 2, 4, 4);
                g2.drawLine(x + size / 2, y + size / 2, x + size - 3, y + 3);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Y-shaped Antibody / Serology Molecular icon.
     */
    public static Icon getSerologyIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.RED_PRIMARY);
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = x + size / 2;
                int cy = y + size / 2;
                g2.drawLine(cx, y + size - 3, cx, cy);
                g2.drawLine(cx, cy, x + 3, y + 4);
                g2.drawLine(cx, cy, x + size - 3, y + 4);
                g2.fillOval(x + 1, y + 2, 4, 4);
                g2.fillOval(x + size - 5, y + 2, 4, 4);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Hospital / Medical Cross Shield icon.
     */
    public static Icon getHospitalIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.RED_PRIMARY);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawRoundRect(x + 2, y + 2, size - 4, size - 4, 4, 4);
                int cx = x + size / 2;
                int cy = y + size / 2;
                int r = size / 4;
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(cx - r, cy, cx + r, cy);
                g2.drawLine(cx, cy - r, cx, cy + r);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Clock / Donation History Log icon.
     */
    public static Icon getHistoryIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GRAY_MUTED);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x + 2, y + 2, size - 4, size - 4);
                int cx = x + size / 2;
                int cy = y + size / 2;
                g2.drawLine(cx, cy, cx, y + 5);
                g2.drawLine(cx, cy, x + size - 5, cy + 2);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Globe / Regional API icon.
     */
    public static Icon getGlobeIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.BLUE_INFO);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x + 2, y + 2, size - 4, size - 4);
                g2.drawOval(x + size / 3, y + 2, size / 3, size - 4);
                g2.drawLine(x + 2, y + size / 2, x + size - 2, y + size / 2);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Upload Tray + Upward Arrow icon.
     */
    public static Icon getUploadIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : Color.WHITE);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = x + size / 2;
                g2.drawLine(cx, y + size - 6, cx, y + 3);
                g2.drawLine(cx - 4, y + 7, cx, y + 3);
                g2.drawLine(cx + 4, y + 7, cx, y + 3);
                g2.drawLine(x + 3, y + size - 2, x + size - 3, y + size - 2);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Document / Certificate icon.
     */
    public static Icon getDocumentIcon(int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GRAY_MUTED);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawRoundRect(x + 3, y + 2, size - 6, size - 4, 3, 3);
                g2.drawLine(x + 6, y + 6, x + size - 6, y + 6);
                g2.drawLine(x + 6, y + 10, x + size - 6, y + 10);
                g2.drawLine(x + 6, y + 14, x + size - 8, y + 14);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    /**
     * Sun / Moon theme toggle icons.
     */
    public static Icon getThemeIcon(int size, Color color, boolean isDark) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color != null ? color : ThemeManager.GRAY_MUTED);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = x + size / 2;
                int cy = y + size / 2;
                if (isDark) {
                    // Sun rays + circle
                    int r = size / 5;
                    g2.drawOval(cx - r, cy - r, r * 2, r * 2);
                    g2.drawLine(cx, y + 2, cx, y + 4);
                    g2.drawLine(cx, y + size - 4, cx, y + size - 2);
                    g2.drawLine(x + 2, cy, x + 4, cy);
                    g2.drawLine(x + size - 4, cy, x + size - 2, cy);
                } else {
                    // Crescent moon
                    g2.drawArc(x + 3, y + 3, size - 6, size - 6, 40, 240);
                    g2.drawArc(x + 6, y + 4, size - 8, size - 8, 60, 200);
                }
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }
}
