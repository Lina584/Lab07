package com.roboticarm.viewer;

import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.paint.Color;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class Cargador {

    /**
     * Sistema de carga modular para archivos de geometría en formato OBJ
     * Compatible con recursos empaquetados y archivos en sistema de ficheros
     * Transforma datos geométricos en mallas triangulares renderizables
     */
    public static MeshView loadObjFile(String filename) {
        try {
            // Colecciones para almacenamiento temporal de datos geométricos
            List<Float> pointCloud = new ArrayList<>();
            List<Float> textureCoordinates = new ArrayList<>();
            List<Integer> faceConnections = new ArrayList<>();

            // Gestión de entrada desde múltiples orígenes
            InputStream embeddedResource = Cargador.class.getResourceAsStream("/models/" + filename);
            BufferedReader inputReader;

            if (embeddedResource != null) {
                // Ruta primaria: cargar desde JAR empaquetado
                inputReader = new BufferedReader(new InputStreamReader(embeddedResource));
                System.out.println("Inicializando: " + filename + " (recurso interno)");
            } else {
                // Ruta alternativa: acceso directo al sistema de archivos
                inputReader = new BufferedReader(new FileReader(filename));
                System.out.println("Inicializando: " + filename + " (archivo local)");
            }

            // Procesamiento secuencial de líneas
            String dataLine;
            while ((dataLine = inputReader.readLine()) != null) {
                dataLine = dataLine.trim();
                
                // Extracción de coordenadas de vértices
                if (dataLine.startsWith("v ")) {
                    String[] vertexData = dataLine.split("\\s+");
                    if (vertexData.length >= 4) {
                        pointCloud.add(Float.parseFloat(vertexData[1]));
                        pointCloud.add(Float.parseFloat(vertexData[2]));
                        pointCloud.add(Float.parseFloat(vertexData[3]));
                    }
                } 
                // Extracción de coordenadas de mapeo de texturas
                else if (dataLine.startsWith("vt ")) {
                    String[] texData = dataLine.split("\\s+");
                    if (texData.length >= 3) {
                        textureCoordinates.add(Float.parseFloat(texData[1]));
                        textureCoordinates.add(Float.parseFloat(texData[2]));
                    }
                } 
                // Extracción de conectividad de caras
                else if (dataLine.startsWith("f ")) {
                    String[] faceData = dataLine.split("\\s+");
                    // Procesamiento de triángulos (3 vértices por cara)
                    for (int i = 1; i <= 3; i++) {
                        if (i < faceData.length) {
                            String[] vertexReference = faceData[i].split("/");
                            
                            // Índice de punto geométrico
                            int pointIndex = Integer.parseInt(vertexReference[0]) - 1;
                            faceConnections.add(pointIndex);
                            
                            // Índice de coordenada de textura
                            if (vertexReference.length > 1 && !vertexReference[1].isEmpty()) {
                                int texIndex = Integer.parseInt(vertexReference[1]) - 1;
                                faceConnections.add(texIndex);
                            } else {
                                faceConnections.add(0);
                            }
                        }
                    }
                }
            }

            inputReader.close();
            System.out.println("Geometría procesada: " + pointCloud.size()/3 + " puntos | " + faceConnections.size()/6 + " polígonos");

            // Instanciar estructura de malla triangular
            TriangleMesh triangulatedGeometry = new TriangleMesh();

            // Conversión de colección a arreglo de puntos
            float[] pointArray = new float[pointCloud.size()];
            for (int i = 0; i < pointCloud.size(); i++) {
                pointArray[i] = pointCloud.get(i);
            }

            // Manejo de ausencia de datos de textura
            if (textureCoordinates.isEmpty()) {
                textureCoordinates.add(0.0f);
                textureCoordinates.add(0.0f);
            }

            // Conversión de colección a arreglo de texturas
            float[] texArray = new float[textureCoordinates.size()];
            for (int i = 0; i < textureCoordinates.size(); i++) {
                texArray[i] = textureCoordinates.get(i);
            }

            // Conversión de colección a arreglo de conectividad
            int[] faceArray = new int[faceConnections.size()];
            for (int i = 0; i < faceConnections.size(); i++) {
                faceArray[i] = faceConnections.get(i);
            }

            // Asignación de datos a estructura de malla
            triangulatedGeometry.getPoints().setAll(pointArray);
            triangulatedGeometry.getTexCoords().setAll(texArray);
            triangulatedGeometry.getFaces().setAll(faceArray);

            // Envolvimiento en vista renderizable
            MeshView geometricMesh = new MeshView(triangulatedGeometry);

            // Asignación de material de presentación
            PhongMaterial surfaceAppearance = new PhongMaterial();
            surfaceAppearance.setDiffuseColor(Color.LIGHTGRAY);
            surfaceAppearance.setSpecularColor(Color.WHITE);
            geometricMesh.setMaterial(surfaceAppearance);

            System.out.println("✓ " + filename + " completamente operativo!");
            return geometricMesh;

        } catch (Exception e) {
            System.err.println("Fallo en lectura OBJ: " + filename);
            e.printStackTrace();
            return null;
        }
    }
}
