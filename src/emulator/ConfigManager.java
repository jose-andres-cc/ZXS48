import java.io.*;
import java.util.*;

// Gestor del fichero de configuración
//
/******************************************
 * # Config file model
 * [App]
 * name=Mi Aplicación
 * version=1
 * debug=true
 * 
 * [User]
 * language=es
 * theme=dark
 ******************************************/

public class ConfigManager {
    private Map<String, Properties> sections; // Mapa de secciones y sus propiedades
    private Map<String, List<String>> comments; // Mapa de secciones y sus comentarios
    private String filePath;
    private boolean dirtyConfig;

    // Constructor
    public ConfigManager(String filePath) {
        this.filePath = filePath;
        this.sections = new LinkedHashMap<>(); // Mantener el orden de las secciones
        this.comments = new LinkedHashMap<>(); // Mantener comentarios de cada sección
        loadFromFile(); // Intentar cargar datos existentes
        dirtyConfig = false;
    }

    // Obtener o crear una sección
    private Properties getSection(String section) {
        return sections.computeIfAbsent(section, k -> new Properties());
    }

    // Obtener o crear comentarios de una sección
    private List<String> getComments(String section) {
        return comments.computeIfAbsent(section, k -> new ArrayList<>());
    }

    // Asignar un valor en una sección
    // String
    public void set(String section, String key, String value) {
        Properties properties = getSection(section);
        properties.setProperty(key, value);
        dirtyConfig = true;
    }

    // Int
    public void set(String section, String key, int value) {
        set(section, key, String.valueOf(value));
        dirtyConfig = true;
    }

    // Boolean
    public void set(String section, String key, boolean value) {
        set(section, key, String.valueOf(value));
        dirtyConfig = true;
    }

    // Recuperar un valor como String
    public String get(String section, String key, String defaultValue) {
        Properties properties = getSection(section);
        return properties.getProperty(key, defaultValue);
    }

    // Recuperar un valor como int
    public int getInt(String section, String key, int defaultValue) {
        try {
            return Integer.parseInt(get(section, key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            System.err.println("Error al convertir '" + key + "' a int en la sección [" + section
                    + "]. Usando valor predeterminado: " + defaultValue);
            return defaultValue;
        }
    }

    // Recuperar un valor como boolean
    public boolean getBoolean(String section, String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(section, key, String.valueOf(defaultValue)));
    }

    // Guardar configuraciones en el fichero, preservando comentarios
    public void saveToFile() {
        if (dirtyConfig) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
                for (Map.Entry<String, Properties> entry : sections.entrySet()) {
                    String sectionName = entry.getKey();
                    Properties properties = entry.getValue();
                    List<String> sectionComments = getComments(sectionName);

                    // Escribir comentarios de la sección
                    for (String comment : sectionComments) {
                        writer.write(comment);
                        writer.newLine();
                    }

                    // Escribir encabezado de sección
                    writer.write("[" + sectionName + "]");
                    writer.newLine();

                    // Escribir pares clave-valor con sus comentarios asociados
                    for (String key : properties.stringPropertyNames()) {
                        List<String> keyComments = getComments(sectionName + "." + key);
                        for (String comment : keyComments) {
                            writer.write(comment);
                            writer.newLine();
                        }
                        writer.write(key + "=" + properties.getProperty(key));
                        writer.newLine();
                    }

                    writer.newLine(); // Separar secciones con una línea en blanco
                }
                System.out.println("Configuración guardada en " + filePath);
                dirtyConfig = false;
            } catch (IOException e) {
                System.err.println("Error al guardar la configuración: " + e.getMessage());
            }
        }
    }

    // Cargar configuraciones desde el fichero, preservando comentarios
    public void loadFromFile() {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String currentSection = null;
            Properties currentProperties = null;
            List<String> tempComments = new ArrayList<>();

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();

                // Detectar y almacenar comentarios
                if (line.startsWith("#") || line.startsWith(";")) {
                    tempComments.add(line);
                    continue;
                }

                // Detectar encabezado de sección
                if (line.startsWith("[") && line.endsWith("]")) {
                    currentSection = line.substring(1, line.length() - 1);
                    currentProperties = getSection(currentSection);
                    getComments(currentSection).addAll(tempComments);
                    tempComments.clear();
                } else if (currentProperties != null) {
                    // Procesar clave=valor dentro de una sección
                    String[] keyValue = line.split("=", 2);
                    if (keyValue.length == 2) {
                        String key = keyValue[0].trim();
                        String value = keyValue[1].trim();
                        currentProperties.setProperty(key, value);
                        getComments(currentSection + "." + key).addAll(tempComments);
                    }
                    tempComments.clear();
                }
            }

            System.out.println("Configuración cargada desde " + filePath);
        } catch (FileNotFoundException e) {
            System.out.println("Archivo de configuración no encontrado, se usará una configuración nueva.");
        } catch (IOException e) {
            System.err.println("Error al cargar la configuración: " + e.getMessage());
        }
    }

    // Mostrar todas las configuraciones con comentarios
    public void printAll() {
        for (Map.Entry<String, Properties> entry : sections.entrySet()) {
            String sectionName = entry.getKey();
            List<String> sectionComments = getComments(sectionName);

            // Mostrar comentarios de la sección
            for (String comment : sectionComments) {
                System.out.println(comment);
            }

            // Mostrar nombre de la sección
            System.out.println("[" + sectionName + "]");

            Properties properties = entry.getValue();
            for (String key : properties.stringPropertyNames()) {
                List<String> keyComments = getComments(sectionName + "." + key);
                for (String comment : keyComments) {
                    System.out.println(comment);
                }
                System.out.println(key + " = " + properties.getProperty(key));
            }
            System.out.println();
        }
    }
}
