import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class IlluminationApp extends JPanel {
    private static final double SCALE_FACTOR = 1.5;
    private Point3[] vertices;
    private Light light;
    private Point3 camera;
    private Color objectColor;

    // Coeficientes del material
    private double Ka = 0.2; // ambiental
    private double Kd = 0.7; // difusa
    private double Ks = 0.5; // especular
    private int shininess = 32;

    public IlluminationApp() {
        setPreferredSize(new Dimension(400, 400));
        setBackground(Color.WHITE);

        // Definir el rectángulo en Z = -100 (como en el enunciado)
        vertices = new Point3[]{
                new Point3(-100, -100, -100), // P0
                new Point3(100, -100, -100),  // P1
                new Point3(100, 100, -100),   // P2
                new Point3(-100, 100, -100)   // P3
        };

        // Cámara en el origen mirando hacia -Z
        camera = new Point3(0, 0, 0);

        // Luz blanca (1, 1, 1) inicialmente en la cámara
        light = new Light(new Point3(0, 0, 0), new Color(255, 255, 255));

        // Objeto azul (0, 0, 1) -> RGB(0, 0, 255)
        objectColor = new Color(0, 0, 255);

        // Teclas para mover la luz
        setFocusable(true);
        requestFocusInWindow();

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                double moveStep = 10.0;
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:
                        light.position.x -= moveStep;
                        break;
                    case KeyEvent.VK_RIGHT:
                        light.position.x += moveStep;
                        break;
                    case KeyEvent.VK_UP:
                        light.position.y += moveStep;
                        break;
                    case KeyEvent.VK_DOWN:
                        light.position.y -= moveStep;
                        break;
                }
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // Normal del rectángulo (hacia la cámara +Z)
        double[] normal = {0, 0, 1};

        // Punto de la superficie para cálculos
        Point3 surfacePoint = new Point3(0, 0, -100);

        // Vector hacia la luz L = (luz - punto)
        double[] L = {
                light.position.x - surfacePoint.x,
                light.position.y - surfacePoint.y,
                light.position.z - surfacePoint.z
        };
        normalize(L);

        // Vector hacia la cámara V = (cámara - punto)
        double[] V = {
                camera.x - surfacePoint.x,
                camera.y - surfacePoint.y,
                camera.z - surfacePoint.z
        };
        normalize(V);

        // Cálculo del producto punto normal-luz
        double dotNL = dot(normal, L);

        // CORRECCIÓN: Aplicar componentes RGB de la luz blanca (1,1,1)
        double lightRed = light.color.getRed() / 255.0;   // 1.0
        double lightGreen = light.color.getGreen() / 255.0; // 1.0
        double lightBlue = light.color.getBlue() / 255.0;  // 1.0

        // Componente ambiental - la luz blanca afecta todos los componentes por igual
        double ambientRed = Ka * lightRed;
        double ambientGreen = Ka * lightGreen;
        double ambientBlue = Ka * lightBlue;

        double diffuseRed = 0, diffuseGreen = 0, diffuseBlue = 0;
        double specularRed = 0, specularGreen = 0, specularBlue = 0;

        if (dotNL > 0) {
            // Componente difusa - la luz blanca se multiplica por el material
            diffuseRed = Kd * dotNL * lightRed;
            diffuseGreen = Kd * dotNL * lightGreen;
            diffuseBlue = Kd * dotNL * lightBlue;

            // Vector reflejado R = 2*(N·L)*N - L
            double[] R = {
                    2 * dotNL * normal[0] - L[0],
                    2 * dotNL * normal[1] - L[1],
                    2 * dotNL * normal[2] - L[2]
            };
            normalize(R);

            // Componente especular - la luz blanca produce reflejo blanco
            double dotRV = Math.max(0, dot(R, V));
            double specularIntensity = Ks * Math.pow(dotRV, shininess);
            specularRed = specularIntensity * lightRed;
            specularGreen = specularIntensity * lightGreen;
            specularBlue = specularIntensity * lightBlue;
        }

        // CORRECCIÓN: Aplicar cada componente al material azul por separado
        double materialRed = objectColor.getRed() / 255.0;   // 0.0
        double materialGreen = objectColor.getGreen() / 255.0; // 0.0
        double materialBlue = objectColor.getBlue() / 255.0;  // 1.0

        // Intensidad final para cada componente RGB
        double finalRed = materialRed * (ambientRed + diffuseRed + specularRed);
        double finalGreen = materialGreen * (ambientGreen + diffuseGreen + specularGreen);
        double finalBlue = materialBlue * (ambientBlue + diffuseBlue + specularBlue);

        // Asegurar que estén en el rango correcto
        finalRed = Math.min(1.0, Math.max(0.0, finalRed));
        finalGreen = Math.min(1.0, Math.max(0.0, finalGreen));
        finalBlue = Math.min(1.0, Math.max(0.0, finalBlue));

        // Convertir a valores de color 0-255
        int r = (int) (finalRed * 255);
        int gValue = (int) (finalGreen * 255);
        int b = (int) (finalBlue * 255);

        Color shadedColor = new Color(r, gValue, b);
        g2d.setColor(shadedColor);

        // Convertir a coordenadas de pantalla
        int[] xs = new int[vertices.length];
        int[] ys = new int[vertices.length];
        int w = getWidth();
        int h = getHeight();

        for (int i = 0; i < vertices.length; i++) {
            xs[i] = (int) (w / 2 + vertices[i].x * SCALE_FACTOR);
            ys[i] = (int) (h / 2 - vertices[i].y * SCALE_FACTOR);
        }

        g2d.fillPolygon(xs, ys, vertices.length);

        // Dibujar la posición de la luz (ahora en blanco como el enunciado)
        int lx = (int) (w / 2 + light.position.x * SCALE_FACTOR);
        int ly = (int) (h / 2 - light.position.y * SCALE_FACTOR);

        // CORRECCIÓN: La luz se dibuja en blanco como indica el enunciado
        g2d.setColor(Color.WHITE);
        g2d.fillOval(lx - 8, ly - 8, 16, 16);
        g2d.setColor(Color.BLACK);
        g2d.drawOval(lx - 8, ly - 8, 16, 16);

        // Información en pantalla
        g2d.setColor(Color.BLACK);
        g2d.drawString("Usa flechas para mover la luz BLANCA", 10, 20);
        g2d.drawString(String.format("Luz: (%.0f, %.0f, %.0f)",
                light.position.x, light.position.y, light.position.z), 10, 40);
        g2d.drawString(String.format("Iluminación: A=%.2f D=%.2f S=%.2f",
                (ambientRed + ambientGreen + ambientBlue) / 3,
                (diffuseRed + diffuseGreen + diffuseBlue) / 3,
                (specularRed + specularGreen + specularBlue) / 3), 10, 60);
    }

    // --- Utilidades de vectores ---
    private double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private void normalize(double[] v) {
        double len = Math.sqrt(v[0]*v[0] + v[1]*v[1] + v[2]*v[2]);
        if (len > 1e-10) {
            v[0] /= len;
            v[1] /= len;
            v[2] /= len;
        }
    }
}