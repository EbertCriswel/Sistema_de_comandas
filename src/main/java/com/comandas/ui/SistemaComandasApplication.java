package com.comandas.ui;

import com.comandas.domain.enums.*;
import com.comandas.domain.model.*;
import com.comandas.seed.DataSeeder;
import com.comandas.seed.DataSeeder.Aplicacao;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.net.URL;

public final class SistemaComandasApplication extends Application {
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private Aplicacao app;
    private Stage stage;
    private TabPane tabs;
    private Tab gestaoTab;
    private Label usuarioAtualLabel;
    private TilePane gradeMesas;
    private VBox detalhesComanda;
    private VBox itensComanda;
    private Label tituloDetalhes;
    private Label estadoDetalhes;
    private Label totalDetalhes;
    private ComboBox<Garcom> seletorGarcom;
    private ComboBox<Cliente> seletorCliente;
    private ComboBox<Produto> seletorProduto;
    private ComboBox<FormaPagamento> seletorForma;
    private Spinner<Integer> quantidade;
    private Button adicionarItemButton;
    private Mesa mesaSelecionada;
    private TableView<Produto> tabelaProdutos;
    private TableView<Mesa> tabelaMesas;
    private TableView<Garcom> tabelaGarcons;
    private TableView<Cliente> tabelaClientes;
    private TableView<Usuario> tabelaUsuarios;
    private TextField buscaFuncionarios;
    private ComboBox<String> filtroPerfilFuncionarios;
    private Label resumoFuncionarios;
    private Button redefinirSenhaFuncionario;
    private Button inativarFuncionario;
    private ListView<String> relatorioLista;
    private ListView<String> auditoriaLista;
    private String matriculaOriginalEdicao;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        app = DataSeeder.criarPersistente();
        stage.setTitle("Comandas | Salão");
        stage.setMinWidth(800);
        stage.setMinHeight(560);
        boolean recuperacao = Boolean.parseBoolean(System.getenv("COMANDAS_RECUPERAR_ACESSO"));
        Parent telaInicial = recuperacao ? telaPrimeiroAcesso(true)
                : app.sessao().existeSenhaConfigurada() ? telaLogin() : telaPrimeiroAcesso(false);
        stage.setScene(criarScene(telaInicial));
        stage.show();
    }

    private Scene criarScene(Parent conteudo) {
        Scene scene = new Scene(conteudo, 1180, 760);
        URL stylesheet = getClass().getResource("/com/comandas/ui/comandas.css");
        if (stylesheet == null) throw new IllegalStateException("Folha de estilos JavaFX não encontrada.");
        scene.getStylesheets().add(stylesheet.toExternalForm());
        return scene;
    }

    private Parent telaLogin() {
        TextField login = campo("Login (ex.: gerente)");
        PasswordField senha = new PasswordField();
        senha.setPromptText("Senha");
        Button entrar = new Button("Entrar");
        entrar.getStyleClass().add("button-primary");
        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.setOnAction(event -> {
    char[] credencial = senha.getText().toCharArray();

    try {
        Usuario autenticado =
                app.sessao().autenticar(login.getText(), credencial);
        mostrarSistema();

    } catch (RuntimeException exception) {
        mostrarErro(exception);
    } finally {
        java.util.Arrays.fill(credencial, '\0');
        senha.clear();
    }
});
        senha.setOnAction(event -> entrar.fire());
        VBox card = new VBox(14, marcaLogin(), labelLogin("Acesso da equipe"),
                labelLoginSecundario("Use o login criado pelo gerente e a senha definida para sua conta."),
                login, senha, entrar);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(390);
        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-screen");
        return root;
    }

    private Parent telaPrimeiroAcesso(boolean recuperacao) {
        List<Usuario> gestores = app.sessao().usuarios().stream()
                .filter(u -> u.isAtivo() && (u.getPerfil() == PerfilUsuario.GERENTE || u.getPerfil() == PerfilUsuario.ADMIN))
                .toList();
        ComboBox<Usuario> responsavel = new ComboBox<>(FXCollections.observableArrayList(gestores));
        responsavel.setPromptText("Selecione gerente ou administrador");
        responsavel.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Usuario usuario, boolean vazio) {
                super.updateItem(usuario, vazio);
                setText(vazio || usuario == null ? null : usuario.getNome() + " (" + usuario.getPerfil()
                        + ") · login: " + usuario.getLogin());
            }
        });
        responsavel.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Usuario usuario, boolean vazio) {
                super.updateItem(usuario, vazio);
                setText(vazio || usuario == null ? null : usuario.getNome() + " (" + usuario.getPerfil()
                        + ") · login: " + usuario.getLogin());
            }
        });
        gestores.stream().filter(u -> u.getPerfil() == PerfilUsuario.GERENTE).findFirst()
                .or(() -> gestores.stream().findFirst()).ifPresent(responsavel::setValue);
        PasswordField senha = new PasswordField();
        senha.setPromptText("Nova senha (mínimo 8 caracteres)");
        PasswordField confirmar = new PasswordField();
        confirmar.setPromptText("Confirme a senha");
        Button configurar = new Button("Configurar acesso");
        configurar.getStyleClass().add("button-primary");
        configurar.setMaxWidth(Double.MAX_VALUE);
        configurar.setOnAction(event -> {
            char[] primeira = senha.getText().toCharArray();
            char[] segunda = confirmar.getText().toCharArray();
            try {
                if (responsavel.getValue() == null) throw new IllegalArgumentException("Selecione o responsável.");
                if (!java.util.Arrays.equals(primeira, segunda))
                    throw new IllegalArgumentException("As senhas não coincidem.");
                responsavel.getValue().configurarSenha(primeira);
                app.sessao().autenticar(responsavel.getValue().getLogin(), primeira);
                app.persistir();
                mostrarSistema();
            } catch (RuntimeException exception) {
                mostrarErro(exception);
            } finally {
                java.util.Arrays.fill(primeira, '\0');
                java.util.Arrays.fill(segunda, '\0');
                senha.clear();
                confirmar.clear();
            }
        });
        VBox card = new VBox(14, marcaLogin(), labelLogin(recuperacao ? "Recuperar acesso" : "Primeiro acesso"),
                labelLoginSecundario(recuperacao
                        ? "Redefina a senha de um gerente local. Os outros dados serão preservados."
                        : "Defina uma senha para o gerente. Você entrará no sistema em seguida."),
                responsavel, senha, confirmar, configurar);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(430);
        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-screen");
        return root;
    }

    private void mostrarSistema() {
        stage.setScene(criarScene(criarInterface()));
        atualizar();
    }

    private void sair() {
    try {
        app.persistir();
    } catch (RuntimeException exception) {
        mostrarErro(exception);
        return;
    }

    mesaSelecionada = null;

    app.sessao().encerrarSessao();

    stage.setScene(criarScene(telaLogin()));
    }

    private Parent criarInterface() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");
        root.setTop(cabecalho());

        tabs = new TabPane();
        tabs.getStyleClass().add("main-tabs");
        Tab salao = new Tab("Salão", criarTelaSalao());
        salao.setClosable(false);
        gestaoTab = new Tab("Gestão", criarTelaGestao());
        gestaoTab.setClosable(false);
        tabs.getTabs().addAll(salao, gestaoTab);
        root.setCenter(tabs);
        return root;
    }

    private Parent cabecalho() {
        HBox header = new HBox(18);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);

        StackPane marca = new StackPane(new Label("C"));
        marca.getStyleClass().add("brand-mark");
        Label nome = new Label("Comandas");
        nome.getStyleClass().add("brand-name");
        Label contexto = new Label("PAINEL DO SALÃO");
        contexto.getStyleClass().add("brand-caption");
        VBox identidade = new VBox(1, nome, contexto);
        header.getChildren().addAll(marca, identidade, spacer());

        usuarioAtualLabel = new Label();
        usuarioAtualLabel.getStyleClass().add("header-user");
        Button sair = new Button("Sair");
        sair.getStyleClass().add("button-secondary");
        sair.setOnAction(event -> sair());
        header.getChildren().addAll(usuarioAtualLabel, sair);
        return header;
    }

    private Parent criarTelaSalao() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(24, 28, 24, 28));

        HBox heading = new HBox(12);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox titulos = new VBox(4);
        Label titulo = new Label("Mesas");
        titulo.getStyleClass().add("page-title");
        Label subtitulo = new Label("Acompanhe o salão e lance pedidos em poucos passos.");
        subtitulo.getStyleClass().add("page-subtitle");
        titulos.getChildren().addAll(titulo, subtitulo);
        heading.getChildren().addAll(titulos, spacer());
        Label legenda = new Label("● Livre     ● Ocupada     ● Inativa");
        legenda.getStyleClass().add("legend");
        heading.getChildren().add(legenda);
        content.getChildren().add(heading);

        SplitPane split = new SplitPane();
        split.getStyleClass().add("salon-split");
        split.setDividerPositions(0.62);
        gradeMesas = new TilePane();
        gradeMesas.setHgap(14);
        gradeMesas.setVgap(14);
        gradeMesas.setPrefColumns(3);
        gradeMesas.setPadding(new Insets(2, 8, 8, 2));
        ScrollPane mesasScroll = new ScrollPane(gradeMesas);
        mesasScroll.setFitToWidth(true);
        mesasScroll.getStyleClass().add("clean-scroll");
        split.getItems().addAll(mesasScroll, criarPainelComanda());
        HBox.setHgrow(split, Priority.ALWAYS);
        VBox.setVgrow(split, Priority.ALWAYS);
        content.getChildren().add(split);
        return content;
    }

    private Parent criarPainelComanda() {
        detalhesComanda = new VBox(14);
        detalhesComanda.getStyleClass().add("order-panel");
        detalhesComanda.setMinWidth(330);
        detalhesComanda.setPrefWidth(390);

        HBox top = new HBox(8);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox labels = new VBox(4);
        tituloDetalhes = new Label("Selecione uma mesa");
        tituloDetalhes.getStyleClass().add("panel-title");
        estadoDetalhes = new Label(" ");
        estadoDetalhes.getStyleClass().add("status-pill");
        labels.getChildren().addAll(tituloDetalhes, estadoDetalhes);
        top.getChildren().addAll(labels, spacer());
        detalhesComanda.getChildren().add(top);

        seletorGarcom = new ComboBox<>();
        seletorGarcom.setMaxWidth(Double.MAX_VALUE);
        seletorGarcom.setPromptText("Escolha o garçom");
        seletorCliente = new ComboBox<>();
        seletorCliente.setMaxWidth(Double.MAX_VALUE);
        seletorCliente.setPromptText("Cliente (opcional)");
        seletorCliente.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Cliente cliente, boolean vazio) {
                super.updateItem(cliente, vazio);
                setText(vazio || cliente == null ? null
                        : cliente.getNome() + " · " + cliente.getPontosFidelidade() + " pontos");
            }
        });
        seletorCliente.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Cliente cliente, boolean vazio) {
                super.updateItem(cliente, vazio);
                setText(vazio || cliente == null ? null
                        : cliente.getNome() + " · " + cliente.getPontosFidelidade() + " pontos");
            }
        });
        seletorForma = new ComboBox<>(FXCollections.observableArrayList(FormaPagamento.values()));
        seletorForma.setValue(FormaPagamento.PIX);
        seletorForma.setMaxWidth(Double.MAX_VALUE);
        detalhesComanda.getChildren().addAll(
                caption("GARÇOM RESPONSÁVEL"), seletorGarcom,
                caption("CLIENTE"), seletorCliente,
                separator(), caption("ITENS DA COMANDA"));

        itensComanda = new VBox(8);
        ScrollPane itensScroll = new ScrollPane(itensComanda);
        itensScroll.setFitToWidth(true);
        itensScroll.setMinHeight(130);
        itensScroll.setPrefHeight(230);
        itensScroll.getStyleClass().add("clean-scroll");
        VBox.setVgrow(itensScroll, Priority.ALWAYS);
        detalhesComanda.getChildren().add(itensScroll);

        HBox itemControls = new HBox(8);
        seletorProduto = new ComboBox<>();
        seletorProduto.setPromptText("Produto");
        HBox.setHgrow(seletorProduto, Priority.ALWAYS);
        quantidade = new Spinner<>(1, 99, 1);
        quantidade.setPrefWidth(76);
        adicionarItemButton = new Button("Adicionar");
        adicionarItemButton.getStyleClass().add("button-primary");
        adicionarItemButton.setOnAction(event -> executar(this::adicionarItem));
        itemControls.getChildren().addAll(seletorProduto, quantidade, adicionarItemButton);
        detalhesComanda.getChildren().add(itemControls);

        HBox totalRow = new HBox();
        totalRow.setAlignment(Pos.CENTER_LEFT);
        Label totalLabel = new Label("Total");
        totalLabel.getStyleClass().add("total-caption");
        totalDetalhes = new Label(moeda.format(BigDecimal.ZERO));
        totalDetalhes.getStyleClass().add("total-value");
        totalRow.getChildren().addAll(totalLabel, spacer(), totalDetalhes);
        detalhesComanda.getChildren().addAll(separator(), totalRow, caption("FORMA DE PAGAMENTO"), seletorForma);

        Button registrar = new Button("Registrar pagamento");
        registrar.getStyleClass().add("button-secondary");
        registrar.setMaxWidth(Double.MAX_VALUE);
        registrar.setOnAction(event -> executar(() -> {
            Comanda comanda = comandaSelecionada();
            app.comandaService().registrarPagamento(comanda.getId(), seletorForma.getValue(), comanda.calcularTotal());
        }));
        Button confirmar = new Button("Confirmar pagamento");
        confirmar.getStyleClass().add("button-secondary");
        confirmar.setMaxWidth(Double.MAX_VALUE);
        confirmar.setOnAction(event -> executar(() ->
                app.comandaService().confirmarPagamento(comandaSelecionada().getId())));
        Button fechar = new Button("Fechar comanda");
        fechar.getStyleClass().add("button-primary");
        fechar.setMaxWidth(Double.MAX_VALUE);
        fechar.setOnAction(event -> executar(() -> app.comandaService().fechar(comandaSelecionada().getId())));
        Button cancelar = new Button("Cancelar comanda");
        cancelar.getStyleClass().add("button-danger");
        cancelar.setMaxWidth(Double.MAX_VALUE);
        cancelar.setOnAction(event -> pedirMotivoCancelamento());
        VBox pagamentos = new VBox(8, registrar, confirmar, fechar, cancelar);
        detalhesComanda.getChildren().add(pagamentos);
        VBox.setVgrow(itensScroll, Priority.ALWAYS);
        ScrollPane detalhesScroll = new ScrollPane(detalhesComanda);
        detalhesScroll.setFitToWidth(true);
        detalhesScroll.setPannable(true);
        detalhesScroll.setMinWidth(330);
        detalhesScroll.getStyleClass().add("order-scroll");
        return detalhesScroll;
    }

    private Parent criarTelaGestao() {
        TabPane gestao = new TabPane();
        gestao.getStyleClass().add("management-tabs");
        gestao.getTabs().addAll(
                aba("Cardápio", painelProdutos()),
                aba("Cadastros", painelCadastros()),
                aba("Relatórios", painelRelatorios()));
        return gestao;
    }

    private Parent painelProdutos() {
        VBox content = managementPane();
        Label title = new Label("Cardápio");
        title.getStyleClass().add("page-title");
        Label description = new Label("Cadastre produtos, atualize preços e inative itens indisponíveis.");
        description.getStyleClass().add("page-subtitle");
        content.getChildren().addAll(title, description);

        TextField nome = campo("Nome do produto");
        TextField descricao = campo("Descrição");
        ComboBox<CategoriaProduto> categoria = new ComboBox<>(FXCollections.observableArrayList(CategoriaProduto.values()));
        categoria.setPromptText("Categoria");
        TextField preco = campo("Preço (ex.: 12,50)");
        Button novo = new Button("Cadastrar produto");
        novo.getStyleClass().add("button-primary");
        novo.setOnAction(event -> executar(() -> app.catalogoService().cadastrarProduto(
                nome.getText(), descricao.getText(), categoria.getValue(), decimal(preco.getText()))));
        FlowPane form = new FlowPane(10, 8, nome, descricao, categoria, preco, novo);
        form.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().add(form);

        tabelaProdutos = new TableView<>();
        tabelaProdutos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaProdutos.getColumns().addAll(List.of(
                coluna("Produto", Produto::getNome, 2),
                coluna("Descrição", Produto::getDescricao, 3),
                coluna("Categoria", p -> p.getCategoria().name(), 1),
                coluna("Preço", p -> moeda.format(p.getPreco()), 1),
                coluna("Situação", p -> p.isAtivo() ? "Ativo" : "Inativo", 1)));
        VBox.setVgrow(tabelaProdutos, Priority.ALWAYS);
        content.getChildren().add(tabelaProdutos);

        TextField novoPreco = campo("Novo preço");
        Button alterar = new Button("Atualizar preço");
        alterar.getStyleClass().add("button-secondary");
        alterar.setOnAction(event -> executar(() -> {
            Produto selecionado = tabelaProdutos.getSelectionModel().getSelectedItem();
            if (selecionado == null) throw new IllegalArgumentException("Selecione um produto.");
            app.catalogoService().alterarPreco(selecionado.getId(), decimal(novoPreco.getText()));
        }));
        Button inativar = new Button("Inativar produto");
        inativar.getStyleClass().add("button-danger");
        inativar.setOnAction(event -> executar(() -> {
            Produto selecionado = tabelaProdutos.getSelectionModel().getSelectedItem();
            if (selecionado == null) throw new IllegalArgumentException("Selecione um produto.");
            app.catalogoService().inativarProduto(selecionado.getId());
        }));
        content.getChildren().add(new HBox(10, novoPreco, alterar, inativar));
        return content;
    }

    private Parent painelCadastros() {
        VBox content = managementPane();
        Label title = new Label("Cadastros");
        title.getStyleClass().add("page-title");
        content.getChildren().addAll(title, subtabsCadastros());
        return content;
    }

    private Parent subtabsCadastros() {
        TabPane cadastros = new TabPane();
        cadastros.getStyleClass().add("employee-management-tabs");
        cadastros.getTabs().addAll(aba("Funcionários", painelCadastroUsuarios()),
                aba("Mesas", painelCadastroMesas()), aba("Garçons", painelCadastroGarcons()),
                aba("Clientes", painelCadastroClientes()));
        cadastros.getSelectionModel().select(0);
        return cadastros;
    }

    private Parent painelCadastroMesas() {
        VBox pane = managementPane();
        FlowPane form = new FlowPane(8, 8);
        TextField numero = campo("Número");
        TextField local = campo("Localização");
        TextField capacidade = campo("Lugares");
        Button cadastrar = new Button("Adicionar mesa");
        cadastrar.getStyleClass().add("button-primary");
        cadastrar.setOnAction(event -> executar(() -> app.catalogoService().cadastrarMesa(
                new Mesa(Integer.parseInt(numero.getText()), local.getText(), Integer.parseInt(capacidade.getText())))));
        form.getChildren().addAll(numero, local, capacidade, cadastrar);
        tabelaMesas = new TableView<>();
        tabelaMesas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaMesas.getColumns().addAll(List.of(
                coluna("Mesa", m -> Integer.toString(m.getNumero()), 1),
                coluna("Local", Mesa::getLocalizacao, 2),
                coluna("Lugares", m -> Integer.toString(m.getCapacidade()), 1),
                coluna("Situação", m -> m.isAtivo() ? "Ativa" : "Inativa", 1)));
        Button inativar = new Button("Inativar selecionada");
        inativar.getStyleClass().add("button-danger");
        inativar.setOnAction(event -> executar(() -> {
            Mesa selecionada = tabelaMesas.getSelectionModel().getSelectedItem();
            if (selecionada == null) throw new IllegalArgumentException("Selecione uma mesa.");
            app.catalogoService().inativarMesa(selecionada.getNumero());
        }));
        VBox.setVgrow(tabelaMesas, Priority.ALWAYS);
        pane.getChildren().addAll(form, tabelaMesas, inativar);
        return pane;
    }

    private Parent painelCadastroGarcons() {
        VBox pane = managementPane();
        Label instrucao = new Label("Cadastre novos garçons na aba Funcionários. O acesso e o cadastro de garçom são criados juntos.");
        instrucao.getStyleClass().add("page-subtitle");
        tabelaGarcons = new TableView<>();
        tabelaGarcons.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaGarcons.getColumns().addAll(List.of(
                coluna("Matrícula", Garcom::getMatricula, 1),
                coluna("Nome", Garcom::getNome, 2),
                coluna("Telefone", Garcom::getTelefone, 1),
                coluna("Turno", g -> g.getTurno().name(), 1),
                coluna("Situação", g -> g.isAtivo() ? "Ativo" : "Inativo", 1)));
        Button inativar = new Button("Inativar selecionado");
        inativar.getStyleClass().add("button-danger");
        inativar.setOnAction(event -> executar(() -> {
            Garcom selecionado = tabelaGarcons.getSelectionModel().getSelectedItem();
            if (selecionado == null) throw new IllegalArgumentException("Selecione um garçom.");
            app.catalogoService().inativarGarcom(selecionado.getMatricula());
        }));
        VBox.setVgrow(tabelaGarcons, Priority.ALWAYS);
        pane.getChildren().addAll(instrucao, tabelaGarcons, inativar);
        return pane;
    }

    private Parent painelCadastroClientes() {
        VBox pane = managementPane();
        TextField nome = campo("Nome completo");
        TextField cpf = campo("CPF");
        TextField telefone = campo("Telefone");
        TextField email = campo("E-mail");
        CheckBox consentimento = new CheckBox("Consentimento LGPD confirmado");
        Button cadastrar = new Button("Cadastrar cliente");
        cadastrar.getStyleClass().add("button-primary");
        cadastrar.setOnAction(event -> executar(() -> app.catalogoService().cadastrarCliente(
                new Cliente(nome.getText(), cpf.getText(), telefone.getText(), email.getText(), consentimento.isSelected()))));
        FlowPane form = new FlowPane(8, 8, nome, cpf, telefone, email, consentimento, cadastrar);
        tabelaClientes = new TableView<>();
        tabelaClientes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaClientes.getColumns().addAll(List.of(
                coluna("Nome", Cliente::getNome, 2),
                coluna("CPF", Cliente::getCpf, 1),
                coluna("Telefone", Cliente::getTelefone, 1),
                coluna("E-mail", Cliente::getEmail, 2),
                coluna("Pontos", c -> Integer.toString(c.getPontosFidelidade()), 1)));
        VBox.setVgrow(tabelaClientes, Priority.ALWAYS);
        pane.getChildren().addAll(form, tabelaClientes);
        return pane;
    }

    private Parent painelCadastroUsuarios() {
        VBox pane = managementPane();
        Label titulo = new Label("Funcionários e acessos");
        titulo.getStyleClass().add("page-title");
        Label explicacao = new Label("Consulte a equipe cadastrada e gerencie os acessos ao sistema.");
        explicacao.getStyleClass().add("page-subtitle");
        TextField nome = campo("Nome do funcionário");
        TextField login = campo("Login para entrar no sistema");
        ComboBox<PerfilUsuario> perfil = new ComboBox<>(FXCollections.observableArrayList(PerfilUsuario.values()));
        perfil.setPromptText("Função / perfil");
        perfil.setValue(PerfilUsuario.GARCOM);
        PasswordField senha = new PasswordField();
        senha.setPromptText("Senha inicial (mín. 8 caracteres)");
        PasswordField confirmarSenha = new PasswordField();
        confirmarSenha.setPromptText("Digite a senha novamente");

        TextField matricula = campo("Matrícula do garçom");
        TextField telefone = campo("Telefone com DDD");
        ComboBox<Turno> turno = new ComboBox<>(FXCollections.observableArrayList(Turno.values()));
        turno.setPromptText("Turno");
        FlowPane dadosGarcom = new FlowPane(10, 8, matricula, telefone, turno);
        dadosGarcom.visibleProperty().bind(perfil.valueProperty().isEqualTo(PerfilUsuario.GARCOM));
        dadosGarcom.managedProperty().bind(dadosGarcom.visibleProperty());

        Button criar = new Button("Cadastrar funcionário e acesso");
        criar.getStyleClass().add("button-primary");
        criar.setOnAction(event -> {
            char[] credencial = senha.getText().toCharArray();
            char[] confirmacao = confirmarSenha.getText().toCharArray();
            try {
                boolean criado = executar(() -> {
                    if (!java.util.Arrays.equals(credencial, confirmacao))
                        throw new IllegalArgumentException("As senhas não coincidem.");
                    app.catalogoService().cadastrarFuncionario(nome.getText(), login.getText(), perfil.getValue(),
                            credencial, matricula.getText(), telefone.getText(), turno.getValue());
                });
                if (criado) {
                    nome.clear();
                    login.clear();
                    matricula.clear();
                    telefone.clear();
                    turno.setValue(null);
                }
            } finally {
                java.util.Arrays.fill(credencial, '\0');
                java.util.Arrays.fill(confirmacao, '\0');
                senha.clear();
                confirmarSenha.clear();
            }
        });
        FlowPane dadosBasicos = new FlowPane(10, 8, nome, login, perfil);
        FlowPane dadosSenha = new FlowPane(10, 8, senha, confirmarSenha);

        HBox resumo = new HBox(10);
        resumo.getStyleClass().add("employee-summary-row");
        resumoFuncionarios = new Label();
        resumoFuncionarios.getStyleClass().add("employee-summary");
        resumo.getChildren().add(resumoFuncionarios);

        buscaFuncionarios = campo("Buscar por nome ou login");
        buscaFuncionarios.setPrefWidth(300);
        buscaFuncionarios.textProperty().addListener((observable, anterior, atual) -> filtrarFuncionarios());
        filtroPerfilFuncionarios = new ComboBox<>(FXCollections.observableArrayList(
                "Todos os perfis", "GARCOM", "CAIXA", "GERENTE", "ADMIN"));
        filtroPerfilFuncionarios.setValue("Todos os perfis");
        filtroPerfilFuncionarios.valueProperty().addListener((observable, anterior, atual) -> filtrarFuncionarios());
        HBox filtrosFuncionarios = new HBox(10, buscaFuncionarios, filtroPerfilFuncionarios);
        filtrosFuncionarios.setAlignment(Pos.CENTER_LEFT);

        tabelaUsuarios = new TableView<>();
        tabelaUsuarios.getStyleClass().add("employee-table");
        tabelaUsuarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaUsuarios.getColumns().addAll(List.of(
                coluna("FUNCIONÁRIO", Usuario::getNome, 2),
                coluna("LOGIN", Usuario::getLogin, 1.5),
                coluna("FUNÇÃO", u -> perfilAmigavel(u.getPerfil()), 1),
                coluna("EQUIPE", this::resumoCadastroGarcom, 1.5),
                coluna("SITUAÇÃO DO ACESSO", this::situacaoAcessoFuncionario, 1.5)));
        tabelaUsuarios.setPlaceholder(new Label("Nenhum funcionário encontrado. Ajuste os filtros ou cadastre um novo."));
        tabelaUsuarios.setMinHeight(180);
        tabelaUsuarios.setPrefHeight(290);
        redefinirSenhaFuncionario = new Button("Redefinir senha do selecionado");
        Button salvarAlteracoes = new Button("Salvar alterações do garçom");
salvarAlteracoes.getStyleClass().add("button-primary");
salvarAlteracoes.setDisable(true);


salvarAlteracoes.setOnAction(event -> {

    if (matriculaOriginalEdicao == null) {
        mostrarErro(new IllegalArgumentException(
                "Selecione um garçom para editar."
        ));
        return;
    }

    String matriculaAnterior = matriculaOriginalEdicao;

    boolean salvo = executar(() ->
            app.catalogoService().atualizarGarcom(
            matriculaOriginalEdicao,
            matricula.getText(),
            nome.getText(),
            login.getText(),
            telefone.getText(),
            turno.getValue()
    )
    );

    if (salvo) {

        // Atualiza a tabela de funcionários.
        atualizarFuncionarios();

        // Atualiza a tabela específica de garçons.
        tabelaGarcons.setItems(
                FXCollections.observableArrayList(
                        app.catalogoService().garçons()
                )
        );

        // Atualiza os dados dos seletores do salão.
        seletorGarcom.setItems(
                FXCollections.observableArrayList(
                        app.catalogoService().garçons()
                                .stream()
                                .filter(Garcom::isAtivo)
                                .toList()
                )
        );

        // Atualiza o resumo e os dados visuais.
        resumoFuncionarios.setText(
                "%d funcionários cadastrados   ·   %d ativos   ·   %d aguardando senha"
                        .formatted(
                                app.sessao().usuarios().size(),
                                app.sessao().usuarios().stream()
                                        .filter(Usuario::isAtivo).count(),
                                app.sessao().usuarios().stream()
                                        .filter(Usuario::isAtivo)
                                        .filter(u -> !u.possuiSenhaConfigurada())
                                        .count()
                        )
        );

        // Finaliza a edição.
        matriculaOriginalEdicao = null;

        tabelaUsuarios.getSelectionModel().clearSelection();

        matricula.clear();
        telefone.clear();
        turno.setValue(null);

        salvarAlteracoes.setDisable(true);
    }
});

        redefinirSenhaFuncionario.getStyleClass().add("button-secondary");
        redefinirSenhaFuncionario.setDisable(true);
        redefinirSenhaFuncionario.setOnAction(event -> {
            char[] credencial = senha.getText().toCharArray();
            char[] confirmacao = confirmarSenha.getText().toCharArray();
            try {
                executar(() -> {
                    Usuario selecionado = tabelaUsuarios.getSelectionModel().getSelectedItem();
                    if (selecionado == null) throw new IllegalArgumentException("Selecione um funcionário.");
                    if (!java.util.Arrays.equals(credencial, confirmacao))
                        throw new IllegalArgumentException("As senhas não coincidem.");
                    app.catalogoService().alterarSenhaUsuario(selecionado.getId(), credencial);
                });
            } finally {
                java.util.Arrays.fill(credencial, '\0');
                java.util.Arrays.fill(confirmacao, '\0');
                senha.clear();
                confirmarSenha.clear();
            }
        });
        inativarFuncionario = new Button("Inativar acesso selecionado");
        inativarFuncionario.getStyleClass().add("button-danger");
        inativarFuncionario.setDisable(true);
        inativarFuncionario.setOnAction(event -> executar(() -> {
            Usuario selecionado = tabelaUsuarios.getSelectionModel().getSelectedItem();
            if (selecionado == null) throw new IllegalArgumentException("Selecione um funcionário.");
            app.catalogoService().inativarUsuario(selecionado.getId());
        }));
        VBox.setVgrow(tabelaUsuarios, Priority.ALWAYS);
        atualizarFuncionarios();
        Label fluxo = new Label("O funcionário usa o login e a senha inicial que você definir; anote e entregue a senha a ele. Selecione GARÇOM para incluir matrícula, telefone e turno no mesmo cadastro.");
        fluxo.getStyleClass().add("page-subtitle");
        VBox formulario = new VBox(
        10,
        fluxo,
        dadosBasicos,
        dadosGarcom,
        dadosSenha,
        criar,
        salvarAlteracoes,
        redefinirSenhaFuncionario
    );
        formulario.getStyleClass().add("employee-form");
        TitledPane editorFuncionario = new TitledPane("Cadastrar funcionário ou definir senha", formulario);
        editorFuncionario.setExpanded(false);
        editorFuncionario.getStyleClass().add("employee-editor");
        
tabelaUsuarios.getSelectionModel()
        .selectedItemProperty()
        .addListener((observable, anterior, selecionado) -> {

            atualizarAcoesFuncionario(selecionado);

            matriculaOriginalEdicao = null;
            salvarAlteracoes.setDisable(true);

            if (selecionado == null) {
                return;
            }

            editorFuncionario.setExpanded(true);

            nome.setText(selecionado.getNome());
            login.setText(selecionado.getLogin());
            perfil.setValue(selecionado.getPerfil());

            Garcom garcom = app.catalogoService().garçons()
                    .stream()
                    .filter(g -> g.getUsuario().getId()
                            .equals(selecionado.getId()))
                    .findFirst()
                    .orElse(null);

            if (garcom != null) {
                matricula.setText(garcom.getMatricula());
                telefone.setText(garcom.getTelefone());
                turno.setValue(garcom.getTurno());

                // Guarda a matrícula original.
                matriculaOriginalEdicao = garcom.getMatricula();

                salvarAlteracoes.setDisable(false);

            } else {
                matricula.clear();
                telefone.clear();
                turno.setValue(null);
            }

            senha.clear();
            confirmarSenha.clear();
        });

        HBox acoes = new HBox(8, inativarFuncionario);
        acoes.setAlignment(Pos.CENTER_LEFT);
        pane.getChildren().addAll(titulo, explicacao, resumo, filtrosFuncionarios, tabelaUsuarios,
                acoes, editorFuncionario);
        return pane;
    }
    
    private Parent painelRelatorios() {
        VBox pane = managementPane();
        HBox heading = new HBox();
        Label title = new Label("Relatórios e auditoria");
        title.getStyleClass().add("page-title");
        Button atualizar = new Button("Atualizar");
        atualizar.getStyleClass().add("button-secondary");
        atualizar.setOnAction(event -> atualizarRelatorios());
        heading.setAlignment(Pos.CENTER_LEFT);
        heading.getChildren().addAll(title, spacer(), atualizar);
        SplitPane split = new SplitPane();
        split.setDividerPositions(0.52);
        relatorioLista = new ListView<>();
        auditoriaLista = new ListView<>();
        configurarLinhasComQuebra(auditoriaLista);
        VBox relatorios = new VBox(8, caption("RESULTADOS DO PERÍODO"), relatorioLista);
        VBox logs = new VBox(8, caption("ÚLTIMAS AÇÕES"), auditoriaLista);
        VBox.setVgrow(relatorioLista, Priority.ALWAYS);
        VBox.setVgrow(auditoriaLista, Priority.ALWAYS);
        split.getItems().addAll(relatorios, logs);
        VBox.setVgrow(split, Priority.ALWAYS);
        pane.getChildren().addAll(heading, split);
        return pane;
    }

    private void atualizar() {
        PerfilUsuario perfil = app.sessao().usuarioAtual().getPerfil();
        boolean gerencia = perfil == PerfilUsuario.GERENTE || perfil == PerfilUsuario.ADMIN;
        gestaoTab.setDisable(!gerencia);
        if (!gerencia && tabs.getSelectionModel().getSelectedItem() == gestaoTab) {
            tabs.getSelectionModel().select(0);
        }
        seletorGarcom.setItems(FXCollections.observableArrayList(
                app.catalogoService().garçons().stream().filter(Garcom::isAtivo).toList()));
        seletorCliente.setItems(FXCollections.observableArrayList(app.catalogoService().clientes()));
        seletorProduto.setItems(FXCollections.observableArrayList(
                app.catalogoService().produtos().stream().filter(Produto::isAtivo).toList()));
        aplicarGarcomDaSessao();
        usuarioAtualLabel.setText(app.sessao().usuarioAtual().getNome() + "  ·  "
                + app.sessao().usuarioAtual().getPerfil());
        atualizarMesas();
        atualizarComanda();
        if (tabelaProdutos != null) {
    tabelaProdutos.setItems(FXCollections.observableArrayList(
            app.catalogoService().produtos()
    ));
    tabelaProdutos.refresh();
}

if (tabelaMesas != null) {
    tabelaMesas.setItems(FXCollections.observableArrayList(
            app.catalogoService().mesas()
    ));
    tabelaMesas.refresh();
}

if (tabelaGarcons != null) {
    tabelaGarcons.setItems(FXCollections.observableArrayList(
            app.catalogoService().garçons()
    ));
    tabelaGarcons.refresh();
}

if (tabelaClientes != null) {
    tabelaClientes.setItems(FXCollections.observableArrayList(
            app.catalogoService().clientes()
    ));
    tabelaClientes.refresh();
}

if (tabelaUsuarios != null) {
    atualizarFuncionarios();
    tabelaUsuarios.refresh();
}
        if (gerencia && relatorioLista != null) atualizarRelatorios();
    }

    private void atualizarFuncionarios() {

    List<Usuario> usuarios = app.sessao().usuarios();

    long ativos = usuarios.stream()
            .filter(Usuario::isAtivo)
            .count();

    long semSenha = usuarios.stream()
            .filter(Usuario::isAtivo)
            .filter(usuario -> !usuario.possuiSenhaConfigurada())
            .count();

    resumoFuncionarios.setText(
            "%d funcionários cadastrados   ·   %d ativos   ·   %d aguardando senha"
                    .formatted(usuarios.size(), ativos, semSenha)
    );

    filtrarFuncionarios();

if (tabelaUsuarios != null) {
    tabelaUsuarios.refresh();
}
}

    private void filtrarFuncionarios() {
        if (tabelaUsuarios == null || buscaFuncionarios == null || filtroPerfilFuncionarios == null) return;
        String termo = buscaFuncionarios.getText() == null ? "" : buscaFuncionarios.getText().trim().toLowerCase(Locale.ROOT);
        String perfil = filtroPerfilFuncionarios.getValue();
        List<Usuario> filtrados = app.sessao().usuarios().stream()
                .filter(usuario -> usuario.getNome().toLowerCase(Locale.ROOT).contains(termo)
                        || usuario.getLogin().toLowerCase(Locale.ROOT).contains(termo))
                .filter(usuario -> perfil == null || perfil.equals("Todos os perfis")
                        || usuario.getPerfil().name().equals(perfil))
                .toList();
        tabelaUsuarios.setItems(FXCollections.observableArrayList(filtrados));
    }

    private String resumoCadastroGarcom(Usuario usuario) {
        return app.catalogoService().garçons().stream()
                .filter(garcom -> garcom.getUsuario().getId().equals(usuario.getId()))
                .findFirst()
                .map(garcom -> garcom.getMatricula() + " · " + garcom.getTurno())
                .orElse("—");
    }

    private String situacaoAcessoFuncionario(Usuario usuario) {
        if (!usuario.isAtivo()) return "Inativo";
        return usuario.possuiSenhaConfigurada() ? "Ativo · senha pronta" : "Ativo · definir senha";
    }

    private void atualizarAcoesFuncionario(Usuario selecionado) {
        redefinirSenhaFuncionario.setDisable(selecionado == null || !selecionado.isAtivo());
        inativarFuncionario.setDisable(selecionado == null || !selecionado.isAtivo());
    }

    private static String perfilAmigavel(PerfilUsuario perfil) {
        return switch (perfil) {
            case GARCOM -> "Garçom";
            case CAIXA -> "Caixa";
            case GERENTE -> "Gerente";
            case ADMIN -> "Administrador";
        };
    }

    private void atualizarMesas() {
        gradeMesas.getChildren().clear();
        for (Mesa mesa : app.catalogoService().mesas()) {
            Comanda aberta = app.comandaService().abertaNaMesa(mesa.getNumero()).orElse(null);
            EstadoMesa estado = mesa.estado(aberta != null);
            Button card = new Button();
            card.getStyleClass().addAll("table-card", estiloEstado(estado));
            card.setPrefSize(205, 132);
            card.setMinSize(175, 120);
            VBox conteudo = new VBox(8);
            HBox cabecalho = new HBox();
            cabecalho.setAlignment(Pos.CENTER_LEFT);
            Label nome = new Label("Mesa " + mesa.getNumero());
            nome.getStyleClass().add("table-name");
            Label status = new Label(estado.name());
            status.getStyleClass().addAll("table-status", estiloEstado(estado) + "-text");
            cabecalho.getChildren().addAll(nome, spacer(), status);
            Label local = new Label(mesa.getLocalizacao() + " · " + mesa.getCapacidade() + " lugares");
            local.getStyleClass().add("table-meta");
            Label valor = new Label(aberta == null ? "Pronta para atendimento" : moeda.format(aberta.calcularTotal()));
            valor.getStyleClass().add("table-total");
            conteudo.getChildren().addAll(cabecalho, local, spacer(), valor);
            card.setGraphic(conteudo);
            card.setAccessibleText("Mesa " + mesa.getNumero() + ", " + estado.name());
            card.setDisable(estado == EstadoMesa.INATIVA);
            card.setOnAction(event -> {
                if (mesaSelecionada == null || mesaSelecionada.getNumero() != mesa.getNumero()) {
                    seletorCliente.setValue(null);
                }
                mesaSelecionada = mesa;
                atualizarComanda();
            });
            gradeMesas.getChildren().add(card);
        }
    }

    private void atualizarComanda() {
        detalhesComanda.getChildren().removeIf(node -> node.getStyleClass().contains("open-table-button"));
        itensComanda.getChildren().clear();
        aplicarGarcomDaSessao();
        if (mesaSelecionada == null) {
            tituloDetalhes.setText("Selecione uma mesa");
            estadoDetalhes.setText(perfilGarcom() && garcomAssociado() == null
                    ? "Peça ao gerente para vincular seu acesso ao cadastro de garçom."
                    : "Escolha um card para começar");
            totalDetalhes.setText(moeda.format(BigDecimal.ZERO));
            seletorGarcom.setValue(null);
            aplicarGarcomDaSessao();
            seletorGarcom.setDisable(true);
            seletorCliente.setValue(null);
            seletorCliente.setDisable(true);
            seletorProduto.setDisable(true);
            quantidade.setDisable(true);
            adicionarItemButton.setDisable(true);
            exibirAcoesComanda(false, false);
            return;
        }
        tituloDetalhes.setText("Mesa " + mesaSelecionada.getNumero());
        Comanda comanda = app.comandaService().abertaNaMesa(mesaSelecionada.getNumero()).orElse(null);
        if (comanda == null) {
            estadoDetalhes.setText(mesaSelecionada.isAtivo() ? "LIVRE" : "INATIVA");
            totalDetalhes.setText(moeda.format(BigDecimal.ZERO));
            seletorGarcom.setValue(null);
            aplicarGarcomDaSessao();
            seletorCliente.setValue(null);
            seletorGarcom.setDisable(!mesaSelecionada.isAtivo() || !podeAbrir() || perfilGarcom());
            seletorCliente.setDisable(!mesaSelecionada.isAtivo() || !podeAbrir());
            seletorProduto.setDisable(true);
            quantidade.setDisable(true);
            adicionarItemButton.setDisable(true);
            exibirAcoesComanda(false, false);
            if (mesaSelecionada.isAtivo()) {
                Button abrir = new Button("Abrir comanda");
                abrir.getStyleClass().addAll("button-primary", "open-table-button");
                abrir.setMaxWidth(Double.MAX_VALUE);
                abrir.setDisable(!podeAbrir() || (perfilGarcom() && seletorGarcom.getValue() == null));
                abrir.setOnAction(event -> executar(() -> {
                    Garcom garcom = seletorGarcom.getValue();
                    if (garcom == null) throw new IllegalArgumentException("Selecione o garçom responsável.");
                    app.comandaService().abrir(mesaSelecionada.getNumero(), garcom.getMatricula(), seletorCliente.getValue());
                }));
                detalhesComanda.getChildren().add(1, abrir);
            }
            return;
        }

        estadoDetalhes.setText("OCUPADA · " + comanda.getGarcom().getNome());
        renderItens(comanda);
        totalDetalhes.setText(moeda.format(comanda.calcularTotal()));
        seletorGarcom.setValue(comanda.getGarcom());
        seletorGarcom.setDisable(true);
        seletorCliente.setValue(comanda.getCliente());
        seletorCliente.setDisable(true);
        boolean podeLancar = podeAbrir();
        seletorProduto.setDisable(!podeLancar);
        quantidade.setDisable(!podeLancar);
        adicionarItemButton.setDisable(!podeLancar);
        SituacaoPagamento situacao = comanda.getPagamento().map(Pagamento::getSituacao).orElse(null);
        boolean gerente = perfilGerencial();
        exibirAcoesComanda(true, situacao == SituacaoPagamento.PENDENTE);
        detalhesComanda.getChildren().stream()
                .filter(node -> node instanceof VBox box && box.getChildren().stream().anyMatch(child ->
                        child instanceof Button button && button.getText().equals("Cancelar comanda")))
                .map(VBox.class::cast).findFirst().ifPresent(box -> {
                    box.getChildren().get(0).setDisable(!podePagar());
                    box.getChildren().get(1).setDisable(!podePagar() || situacao != SituacaoPagamento.PENDENTE);
                    box.getChildren().get(2).setDisable(!podePagar());
                    box.getChildren().get(3).setDisable(!gerente);
                });
    }

    private void exibirAcoesComanda(boolean aberta, boolean pendente) {
        detalhesComanda.getChildren().stream()
                .filter(node -> node instanceof VBox box && box.getChildren().stream().anyMatch(child ->
                        child instanceof Button button && button.getText().equals("Registrar pagamento")))
                .map(VBox.class::cast).findFirst().ifPresent(box -> {
                    box.setVisible(aberta);
                    box.setManaged(aberta);
                    box.getChildren().get(1).setDisable(!pendente);
                });
    }

    private void renderItens(Comanda comanda) {
        for (Pedido pedido : comanda.getPedidos()) {
            if (pedido.getStatus() != StatusPedido.ATIVO) continue;
            HBox cabecalhoPedido = new HBox(8);
            cabecalhoPedido.setAlignment(Pos.CENTER_LEFT);
            Label tituloPedido = new Label("Pedido · " + pedido.getCriadoEm().atZone(ZoneId.systemDefault())
                    .toLocalTime().withNano(0));
            tituloPedido.getStyleClass().add("item-meta");
            Button cancelarPedido = new Button("Cancelar");
            cancelarPedido.getStyleClass().add("button-danger");
            cancelarPedido.setDisable(!podeAbrir());
            cancelarPedido.setOnAction(event -> executar(() ->
                    app.comandaService().cancelarPedido(comanda.getId(), pedido.getId())));
            cabecalhoPedido.getChildren().addAll(tituloPedido, spacer(), cancelarPedido);
            itensComanda.getChildren().add(cabecalhoPedido);
            for (ItemPedido item : pedido.getItens()) {
                HBox linha = new HBox(8);
                linha.setAlignment(Pos.CENTER_LEFT);
                VBox nomes = new VBox(2);
                Label produto = new Label(item.getProduto().getNome());
                produto.getStyleClass().add("item-name");
                Label detalhe = new Label(item.getQuantidade() + " × " + moeda.format(item.getValorUnitario()));
                detalhe.getStyleClass().add("item-meta");
                nomes.getChildren().addAll(produto, detalhe);
                Label subtotal = new Label(moeda.format(item.calcularSubtotal()));
                subtotal.getStyleClass().add("item-price");
                Spinner<Integer> quantidadeItem = new Spinner<>(1, 999, item.getQuantidade());
                quantidadeItem.setPrefWidth(72);
                Button aplicar = new Button("Salvar");
                aplicar.getStyleClass().add("button-secondary");
                aplicar.setDisable(!podeAbrir());
                aplicar.setOnAction(event -> executar(() -> app.comandaService().alterarQuantidadeItem(
                        comanda.getId(), pedido.getId(), item.getId(), quantidadeItem.getValue())));
                Button remover = new Button("Remover");
                remover.getStyleClass().add("button-danger");
                remover.setDisable(!podeAbrir());
                remover.setOnAction(event -> executar(() -> app.comandaService().removerItem(
                        comanda.getId(), pedido.getId(), item.getId())));
                linha.getChildren().addAll(nomes, spacer(), subtotal, quantidadeItem, aplicar, remover);
                linha.getStyleClass().add("order-line");
                itensComanda.getChildren().add(linha);
            }
        }
        if (itensComanda.getChildren().isEmpty()) {
            Label empty = new Label("Nenhum item lançado ainda.");
            empty.getStyleClass().add("empty-message");
            itensComanda.getChildren().add(empty);
        }
    }

    private void adicionarItem() {
        Comanda comanda = comandaSelecionada();
        Produto produto = seletorProduto.getValue();
        if (produto == null) throw new IllegalArgumentException("Selecione um produto.");
        Pedido pedido = comanda.getPedidos().stream()
                .filter(p -> p.getStatus() == StatusPedido.ATIVO).reduce((anterior, atual) -> atual)
                .orElseGet(() -> app.comandaService().adicionarPedido(comanda.getId()));
        app.comandaService().adicionarItem(comanda.getId(), pedido.getId(), produto.getId(), quantidade.getValue());
    }

    private void pedirMotivoCancelamento() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Cancelar comanda");
        dialog.setHeaderText("Mesa " + (mesaSelecionada == null ? "" : mesaSelecionada.getNumero()));
        dialog.setContentText("Motivo do cancelamento:");
        dialog.showAndWait().ifPresent(motivo -> executar(() ->
                app.comandaService().cancelar(comandaSelecionada().getId(), motivo)));
    }

    private void atualizarRelatorios() {
        if (relatorioLista == null || auditoriaLista == null || !perfilGerencial()) return;
        Instant inicio = LocalDate.now().withDayOfYear(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant fim = Instant.now();
        relatorioLista.getItems().setAll("Faturamento no período: " + moeda.format(app.relatorioService().faturamento(inicio, fim)));
        app.relatorioService().desempenhoGarcom(inicio, fim).forEach((matricula, valor) ->
                relatorioLista.getItems().add("Garçom " + matricula + "  ·  " + moeda.format(valor)));
        app.relatorioService().produtosMaisVendidos(inicio, fim).forEach((id, quantidade) -> {
            String nome = app.catalogoService().produtos().stream().filter(p -> p.getId().equals(id))
                    .map(Produto::getNome).findFirst().orElse("Produto");
            relatorioLista.getItems().add(nome + "  ·  " + quantidade + " un.");
        });
        auditoriaLista.getItems().setAll(app.relatorioService().auditoria().stream()
                .sorted((a, b) -> b.getQuando().compareTo(a.getQuando())).limit(100)
                .map(log -> log.getQuando() + " · " + log.getUsuario().getNome() + " · "
                        + log.getAcao() + " · " + log.getResumo()).toList());
    }

    private boolean executar(Runnable acao) {
        try {
            acao.run();
            app.persistir();
            atualizar();
            return true;
        } catch (RuntimeException exception) {
            mostrarErro(exception);
            return false;
        }
    }

    private void mostrarErro(RuntimeException exception) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.initOwner(stage);
        alert.setTitle("Não foi possível concluir");
        alert.setHeaderText("Confira os dados e tente novamente.");
        alert.setContentText(exception.getMessage() == null ? "Ocorreu um erro inesperado." : exception.getMessage());
        alert.showAndWait();
    }

    private Comanda comandaSelecionada() {
        if (mesaSelecionada == null) throw new IllegalArgumentException("Selecione uma mesa.");
        return app.comandaService().abertaNaMesa(mesaSelecionada.getNumero())
                .orElseThrow(() -> new IllegalArgumentException("Essa mesa não possui comanda aberta."));
    }

    private boolean perfilGerencial() {
        PerfilUsuario perfil = app.sessao().usuarioAtual().getPerfil();
        return perfil == PerfilUsuario.GERENTE || perfil == PerfilUsuario.ADMIN;
    }

    private boolean podePagar() {
        PerfilUsuario perfil = app.sessao().usuarioAtual().getPerfil();
        return perfil == PerfilUsuario.CAIXA || perfil == PerfilUsuario.GERENTE || perfil == PerfilUsuario.ADMIN;
    }

    private boolean podeAbrir() {
        PerfilUsuario perfil = app.sessao().usuarioAtual().getPerfil();
        return perfil == PerfilUsuario.GARCOM || perfil == PerfilUsuario.GERENTE || perfil == PerfilUsuario.ADMIN;
    }

    private boolean perfilGarcom() {
        return app.sessao().usuarioAtual().getPerfil() == PerfilUsuario.GARCOM;
    }

    private void aplicarGarcomDaSessao() {
        if (seletorGarcom == null || !perfilGarcom()) return;
        Usuario usuario = app.sessao().usuarioAtual();
        seletorGarcom.setValue(garcomAssociado(usuario));
    }

    private Garcom garcomAssociado() {
        return garcomAssociado(app.sessao().usuarioAtual());
    }

    private Garcom garcomAssociado(Usuario usuario) {
        return app.catalogoService().garçons().stream()
                .filter(Garcom::isAtivo)
                .filter(garcom -> garcom.getUsuario().getId().equals(usuario.getId()))
                .findFirst().orElse(null);
    }

    private static String estiloEstado(EstadoMesa estado) {
        return switch (estado) {
            case LIVRE -> "free";
            case OCUPADA -> "occupied";
            case INATIVA -> "inactive";
        };
    }

    private static <T> TableColumn<T, String> coluna(String titulo, java.util.function.Function<T, String> valor, double proporcao) {
        TableColumn<T, String> coluna = new TableColumn<>(titulo);
        coluna.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(valor.apply(cell.getValue())));
        coluna.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTooltip(empty || item == null || item.isBlank() ? null : new Tooltip(item));
            }
        });
        coluna.setPrefWidth(proporcao * 120);
        return coluna;
    }

    private static void configurarLinhasComQuebra(ListView<String> lista) {
        lista.setFixedCellSize(-1);
        lista.setCellFactory(ignored -> new ListCell<>() {
            private final Label conteudo = new Label();

            {
                conteudo.setWrapText(true);
                conteudo.prefWidthProperty().bind(widthProperty().subtract(28));
                setGraphic(conteudo);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                conteudo.setText(empty ? "" : item);
                setGraphic(empty ? null : conteudo);
                setText(null);
            }
        });
    }

    private static Tab aba(String titulo, Parent conteudo) {
        ScrollPane scroll = new ScrollPane(conteudo);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.getStyleClass().add("management-scroll");
        Tab tab = new Tab(titulo, scroll);
        tab.setClosable(false);
        return tab;
    }

    private static VBox managementPane() {
        VBox pane = new VBox(14);
        pane.setPadding(new Insets(24));
        pane.getStyleClass().add("management-pane");
        pane.setFillWidth(true);
        return pane;
    }

    private static TextField campo(String prompt) {
        TextField campo = new TextField();
        campo.setPromptText(prompt);
        campo.setPrefWidth(170);
        return campo;
    }

    private static BigDecimal decimal(String texto) {
        if (texto == null || texto.isBlank()) throw new IllegalArgumentException("Informe um valor.");
        return new BigDecimal(texto.trim().replace(",", "."));
    }

    private static Label caption(String texto) {
        Label label = new Label(texto);
        label.getStyleClass().add("section-caption");
        return label;
    }

    private static StackPane marcaLogin() {
        StackPane marca = new StackPane(new Label("C"));
        marca.getStyleClass().add("brand-mark");
        Label nome = new Label("COMANDAS");
        nome.getStyleClass().add("login-brand");
        VBox identidade = new VBox(10, marca, nome);
        identidade.setAlignment(Pos.CENTER_LEFT);
        return new StackPane(identidade);
    }

    private static Label labelLogin(String texto) {
        Label label = new Label(texto);
        label.getStyleClass().add("login-title");
        return label;
    }

    private static Label labelLoginSecundario(String texto) {
        Label label = new Label(texto);
        label.getStyleClass().add("login-subtitle");
        return label;
    }

    private static Region separator() {
        Region line = new Region();
        line.getStyleClass().add("separator");
        line.setMinHeight(1);
        line.setPrefHeight(1);
        return line;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    @Override
    public void stop() {
        if (app != null) app.persistir();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
