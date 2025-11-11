package com.roboticarm.viewer;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.stage.Stage;
import javafx.scene.input.ScrollEvent;

public class Principal extends Application {

    // Configuración de parámetros de visualización
    private static final double CAMERA_INITIAL_DISTANCE = -450;
    private static final double CAMERA_INITIAL_X_ANGLE = 70.0;
    private static final double CAMERA_INITIAL_Y_ANGLE = 320.0;
    private static final double MOUSE_SPEED = 0.1;
    private static final double ROTATION_SPEED = 2.0;

    // Registro de posiciones del ratón
    private double mousePosX, mousePosY, mouseOldX, mouseOldY, mouseDeltaX, mouseDeltaY;

    // Componentes de interfaz de usuario
    private Label baseLabel, brazoALabel, brazoBLabel, puntaLabel;
    private Label cameraInfoLabel;
    private Slider baseSlider, brazoASlider, brazoBSlider, puntaSlider;

    // Sistema de transformación de cámara
    private final Rotate rotateX = new Rotate(0, Rotate.X_AXIS);
    private final Rotate rotateY = new Rotate(0, Rotate.Y_AXIS);
    private final Translate translateCamera = new Translate();

    // Rotaciones articulares del mecanismo
    private final Rotate baseRotation = new Rotate(0, Rotate.Y_AXIS);
    private final Rotate hombroRotation = new Rotate(0, Rotate.Y_AXIS);
    private final Rotate brazoARotation = new Rotate(0, Rotate.X_AXIS);
    private final Rotate brazoBRotation = new Rotate(0, Rotate.X_AXIS);
    private final Rotate puntaRotation = new Rotate(0, Rotate.Y_AXIS);

    // Agrupaciones geométricas del modelo
    private Group baseGroup;
    private Group hombroGroup;
    private Group brazoAGroup;
    private Group brazoBGroup;
    private Group puntaGroup;

    @Override
    public void start(Stage primaryStage) {
        loadAndConfigureScene(primaryStage);
    }

    private void loadAndConfigureScene(Stage primaryStage) {
        // Inicializar volumen de renderizado 3D
        Group renderingRoot = new Group();
        SubScene viewport3D = new SubScene(renderingRoot, 1200, 480, true, SceneAntialiasing.BALANCED);
        viewport3D.setPickOnBounds(true);
        viewport3D.setFill(Color.TRANSPARENT);

        // Configurar sistema de proyección
        PerspectiveCamera perspectiveCamera = new PerspectiveCamera(true);
        perspectiveCamera.setNearClip(0.1);
        perspectiveCamera.setFarClip(10000.0);
        perspectiveCamera.getTransforms().addAll(rotateX, rotateY, translateCamera);
        viewport3D.setCamera(perspectiveCamera);

        // Aplicar valores iniciales de proyección
        rotateX.setAngle(CAMERA_INITIAL_X_ANGLE);
        rotateY.setAngle(CAMERA_INITIAL_Y_ANGLE);
        translateCamera.setZ(CAMERA_INITIAL_DISTANCE);

        // Construir mecanismo articulado
        assembleArm(renderingRoot);

        // Añadir elementos luminosos
        addLights(renderingRoot);

        // Configurar interactividad de entrada
        setupMouseInteraction(viewport3D, perspectiveCamera);

        // Crear sectores de la interfaz
        VBox controlSection = buildControlSection();
        VBox statusSection = buildStatusSection();

        // Organizar layout con controles centrados en base
        VBox mainContainer = new VBox(5);
        mainContainer.setStyle("-fx-background-color: #1a1a2e;");
        mainContainer.setPadding(new Insets(5));
        mainContainer.getChildren().add(viewport3D);
        VBox.setVgrow(viewport3D, Priority.ALWAYS);

        BorderPane rootLayout = new BorderPane();
        rootLayout.setCenter(mainContainer);
        rootLayout.setBottom(controlSection);
        rootLayout.setTop(statusSection);
        rootLayout.setStyle("-fx-background-color: #1a1a2e;");

        ScrollPane controlScrollPane = new ScrollPane(controlSection);
        controlScrollPane.setFitToWidth(true);
        controlScrollPane.setStyle("-fx-control-inner-background: #16213E;");

        rootLayout.setBottom(controlScrollPane);

        Scene mainScene = new Scene(rootLayout, 1280, 600);
        mainScene.setFill(Color.web("#1a1a2e"));
        primaryStage.setTitle("Visualizador de Brazo Robótico");
        primaryStage.setScene(mainScene);
        primaryStage.show();

        updateCameraInfo();
    }

    private void assembleArm(Group root3D) {
        // Instanciar contenedores de componentes
        baseGroup = new Group();
        hombroGroup = new Group();
        brazoAGroup = new Group();
        brazoBGroup = new Group();
        puntaGroup = new Group();

        // Importar geometrías desde modelos OBJ
        MeshView baseMesh = Cargador.loadObjFile("Base.obj");
        MeshView brazoAMesh = Cargador.loadObjFile("Brazo.obj");
        MeshView brazoBMesh = Cargador.loadObjFile("Antebrazo.obj");
        MeshView puntaMesh = Cargador.loadObjFile("Punta.obj");

        // Aplicar texturas y propiedades ópticas
        if (baseMesh != null) {
            PhongMaterial baseMaterial = new PhongMaterial();
            baseMaterial.setDiffuseColor(Color.web("#FF6B35"));
            baseMaterial.setSpecularColor(Color.web("#FFD700"));
            baseMesh.setMaterial(baseMaterial);
            baseGroup.getChildren().add(baseMesh);
        }

        if (brazoAMesh != null) {
            PhongMaterial brazoAMaterial = new PhongMaterial();
            brazoAMaterial.setDiffuseColor(Color.web("#004E89"));
            brazoAMaterial.setSpecularColor(Color.web("#00D4FF"));
            brazoAMesh.setMaterial(brazoAMaterial);
            brazoAGroup.getChildren().add(brazoAMesh);
        }

        if (brazoBMesh != null) {
            PhongMaterial brazoBMaterial = new PhongMaterial();
            brazoBMaterial.setDiffuseColor(Color.web("#F77F00"));
            brazoBMaterial.setSpecularColor(Color.web("#FFAA00"));
            brazoBMesh.setMaterial(brazoBMaterial);
            brazoBGroup.getChildren().add(brazoBMesh);
        }

        if (puntaMesh != null) {
            PhongMaterial puntaMaterial = new PhongMaterial();
            puntaMaterial.setDiffuseColor(Color.web("#06A77D"));
            puntaMaterial.setSpecularColor(Color.web("#26D07C"));
            puntaMesh.setMaterial(puntaMaterial);
            puntaGroup.getChildren().add(puntaMesh);
        }

        // Establecer posiciones y orientaciones espaciales
        baseGroup.getTransforms().addAll();

        hombroGroup.getTransforms().addAll(
                new Translate(47, 45, 9),
                hombroRotation
        );

        brazoAGroup.getTransforms().addAll(
                new Translate(-16, -40, 22),
                brazoARotation
        );

        brazoBGroup.getTransforms().addAll(
                new Translate(6, 80, 5),
                brazoBRotation
        );

        puntaGroup.getTransforms().addAll(
                new Translate(2, 85, 2),
                puntaRotation
        );

        // Establecer dependencias jerárquicas
        brazoBGroup.getChildren().add(puntaGroup);
        brazoAGroup.getChildren().add(brazoBGroup);
        hombroGroup.getChildren().add(brazoAGroup);
        baseGroup.getChildren().add(hombroGroup);
        root3D.getChildren().add(baseGroup);
    }

    private void addLights(Group root3D) {
        // Luz ambiental de fondo
        AmbientLight environmentLight = new AmbientLight(Color.color(0.5, 0.5, 0.6));
        
        // Luz direccional principal
        PointLight mainLight = new PointLight(Color.web("#FF6B35"));
        mainLight.setTranslateX(-150);
        mainLight.setTranslateY(-150);
        mainLight.setTranslateZ(-300);

        // Luz secundaria de relleno
        PointLight secondaryLight = new PointLight(Color.web("#00D4FF"));
        secondaryLight.setTranslateX(150);
        secondaryLight.setTranslateY(120);
        secondaryLight.setTranslateZ(250);

        root3D.getChildren().addAll(environmentLight, mainLight, secondaryLight);
    }

    private void setupMouseInteraction(SubScene scene3D, PerspectiveCamera camera) {
        scene3D.setOnMousePressed((MouseEvent me) -> {
            mousePosX = me.getSceneX();
            mousePosY = me.getSceneY();
            mouseOldX = me.getSceneX();
            mouseOldY = me.getSceneY();
        });

        scene3D.setOnMouseDragged((MouseEvent me) -> {
            mouseOldX = mousePosX;
            mouseOldY = mousePosY;
            mousePosX = me.getSceneX();
            mousePosY = me.getSceneY();
            mouseDeltaX = (mousePosX - mouseOldX);
            mouseDeltaY = (mousePosY - mouseOldY);

            if (me.isPrimaryButtonDown()) {
                rotateY.setAngle(rotateY.getAngle() - mouseDeltaX * MOUSE_SPEED * ROTATION_SPEED);
                rotateX.setAngle(rotateX.getAngle() + mouseDeltaY * MOUSE_SPEED * ROTATION_SPEED);
                updateCameraInfo();
            } else if (me.isSecondaryButtonDown()) {
                translateCamera.setX(translateCamera.getX() + mouseDeltaX * 0.5);
                translateCamera.setY(translateCamera.getY() + mouseDeltaY * 0.5);
                updateCameraInfo();
            }
        });

        scene3D.setOnScroll((ScrollEvent event) -> {
            double z = translateCamera.getZ();
            double newZ = z + event.getDeltaY() * 2;
            if (newZ > -50) newZ = -50;
            if (newZ < -1000) newZ = -1000;
            translateCamera.setZ(newZ);
            updateCameraInfo();
        });
    }

    private VBox buildStatusSection() {
        VBox statusPanel = new VBox(5);
        statusPanel.setPadding(new Insets(8));
        statusPanel.setStyle("-fx-background-color: #0f3460; -fx-border-color: #FF6B35; -fx-border-width: 2px;");
        statusPanel.setPrefHeight(45);

        cameraInfoLabel = new Label("Estado de Cámara: Rotación(0°, 0°) Distancia(-450)");
        cameraInfoLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #00D4FF; -fx-font-weight: bold;");

        Label instructionText = new Label("Control: Arrastrar para Rotar | Click Derecho para Desplazar | Rueda del Ratón para Zoom");
        instructionText.setStyle("-fx-font-size: 9px; -fx-text-fill: #FFD700;");
        instructionText.setWrapText(true);

        statusPanel.getChildren().addAll(cameraInfoLabel, instructionText);
        return statusPanel;
    }

    private void updateCameraInfo() {
        cameraInfoLabel.setText(String.format("Estado de Cámara: Rotación(%.1f°, %.1f°) Distancia(%.1f)",
                rotateX.getAngle(),
                rotateY.getAngle(),
                translateCamera.getZ()));
    }

    private VBox buildControlSection() {
        VBox mainControlPanel = new VBox(10);
        mainControlPanel.setPadding(new Insets(10));
        mainControlPanel.setStyle("-fx-background-color: #16213E; -fx-border-color: #00D4FF; -fx-border-width: 2px;");
        mainControlPanel.setAlignment(Pos.CENTER);

        Label titleLabel = new Label("Panel de Control del Mecanismo");
        titleLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #FF6B35;");

        // Crear contenedor horizontal para los controles con scroll
        HBox sliderContainer = new HBox(12);
        sliderContainer.setAlignment(Pos.CENTER);
        sliderContainer.setPadding(new Insets(8));
        sliderContainer.setSpacing(12);

        // Sección 1: Base
        VBox baseSection = new VBox(5);
        baseSection.setAlignment(Pos.CENTER);
        baseSection.setMinWidth(95);
        baseSlider = new Slider(0, 0, 0);
        baseSlider.setDisable(true);
        baseSlider.setPrefWidth(75);
        baseSlider.setStyle("-fx-control-inner-background: #FF6B35;");
        baseLabel = new Label("Base: Bloqueada");
        baseLabel.setStyle("-fx-text-fill: #FFD700; -fx-font-size: 10px;");
        baseSection.getChildren().addAll(baseLabel, baseSlider);

        // Sección 2: Extremidad Superior
        VBox upperArmSection = new VBox(5);
        upperArmSection.setAlignment(Pos.CENTER);
        upperArmSection.setMinWidth(110);
        brazoASlider = new Slider(-90, 90, 0);
        brazoASlider.setPrefWidth(90);
        brazoASlider.setStyle("-fx-control-inner-background: #004E89;");
        brazoALabel = new Label("Ext. Superior: 0.0°");
        brazoALabel.setStyle("-fx-text-fill: #00D4FF; -fx-font-size: 10px;");
        upperArmSection.getChildren().addAll(brazoALabel, brazoASlider);

        // Sección 3: Extremidad Inferior
        VBox lowerArmSection = new VBox(5);
        lowerArmSection.setAlignment(Pos.CENTER);
        lowerArmSection.setMinWidth(110);
        brazoBSlider = new Slider(-90, 90, 0);
        brazoBSlider.setPrefWidth(90);
        brazoBSlider.setStyle("-fx-control-inner-background: #F77F00;");
        brazoBLabel = new Label("Ext. Inferior: 0.0°");
        brazoBLabel.setStyle("-fx-text-fill: #FFAA00; -fx-font-size: 10px;");
        lowerArmSection.getChildren().addAll(brazoBLabel, brazoBSlider);

        // Sección 4: Efector Final
        VBox endEffectorSection = new VBox(5);
        endEffectorSection.setAlignment(Pos.CENTER);
        endEffectorSection.setMinWidth(110);
        puntaSlider = new Slider(-90, 90, 0);
        puntaSlider.setPrefWidth(90);
        puntaSlider.setStyle("-fx-control-inner-background: #06A77D;");
        puntaLabel = new Label("Efector Final: 0.0°");
        puntaLabel.setStyle("-fx-text-fill: #26D07C; -fx-font-size: 10px;");
        endEffectorSection.getChildren().addAll(puntaLabel, puntaSlider);

        // Agregar secciones al contenedor
        sliderContainer.getChildren().addAll(baseSection, upperArmSection, lowerArmSection, endEffectorSection);

        // Configurar escuchadores de eventos
        setupSliderListeners();

        // Panel de botones
        HBox actionButtonBox = new HBox(10);
        actionButtonBox.setAlignment(Pos.CENTER);
        actionButtonBox.setPadding(new Insets(6));

        Button restorePositionBtn = new Button("Restaurar Posición");
        restorePositionBtn.setStyle("-fx-background-color: #FF6B35; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6px 15px; -fx-font-size: 10px;");
        restorePositionBtn.setOnAction(e -> resetPosition());

        Button resetViewBtn = new Button("Reiniciar Cámara");
        resetViewBtn.setStyle("-fx-background-color: #00D4FF; -fx-text-fill: #16213E; -fx-font-weight: bold; -fx-padding: 6px 15px; -fx-font-size: 10px;");
        resetViewBtn.setOnAction(e -> resetCamera());

        actionButtonBox.getChildren().addAll(restorePositionBtn, resetViewBtn);

        // Ensamblar panel completo
        mainControlPanel.getChildren().addAll(
                titleLabel,
                sliderContainer,
                actionButtonBox
        );

        return mainControlPanel;
    }

    private void setupSliderListeners() {
        baseSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            baseLabel.setText("Base: Bloqueada");
        });

        brazoASlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            brazoARotation.setAngle(newVal.doubleValue());
            brazoALabel.setText(String.format("Ext. Superior: %.1f°", newVal.doubleValue()));
        });

        brazoBSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            brazoBRotation.setAngle(newVal.doubleValue());
            brazoBLabel.setText(String.format("Ext. Inferior: %.1f°", newVal.doubleValue()));
        });

        puntaSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            puntaRotation.setAngle(newVal.doubleValue());
            puntaLabel.setText(String.format("Efector Final: %.1f°", newVal.doubleValue()));
        });
    }

    private void resetPosition() {
        baseSlider.setValue(0);
        brazoASlider.setValue(0);
        brazoBSlider.setValue(0);
        puntaSlider.setValue(0);
    }

    private void resetCamera() {
        rotateX.setAngle(CAMERA_INITIAL_X_ANGLE);
        rotateY.setAngle(CAMERA_INITIAL_Y_ANGLE);
        translateCamera.setX(0);
        translateCamera.setY(0);
        translateCamera.setZ(CAMERA_INITIAL_DISTANCE);
        updateCameraInfo();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
