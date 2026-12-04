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

public final class SistemaComandasApp extends Application {
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private Aplicacao app;
    private Stage stage;
    private TabPane tabs;
    private Tab gestaoTab;
    private ComboBox<Usuario> seletorUsuario;
    private TilePane gradeMesas;
    private VBox detalhesComanda;
    private VBox itensComanda;
    private Label tituloDetalhes;
    private Label estadoDetalhes;
    private Label totalDetalhes;
    private ComboBox<Garcom> seletorGarcom;
    private ComboBox<Produto> seletorProduto;
    private ComboBox<FormaPagamento> seletorForma;
    private Spinner<Integer> quantidade;
    private Button adicionarItemButton;
    private Mesa mesaSelecionada;
    private TableView<Produto> tabelaProdutos;
    private TableView<Mesa> tabelaMesas;
    private TableView<Garcom> tabelaGarcons;
    private TableView<Cliente> tabelaClientes;
    private ListView<String> relatorioLista;
    private ListView<String> auditoriaLista;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        app = DataSeeder.criarPersistente();
        Parent view = criarInterface();
        Scene scene = new Scene(view, 1240, 800);
        URL stylesheet = getClass().getResource("/com/comandas/ui/comandas.css");
        if (stylesheet == null) throw new IllegalStateException("Folha de estilos JavaFX não encontrada.");
        scene.getStylesheets().add(stylesheet.toExternalForm());
        stage.setTitle("Comandas | Salão");
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
        atualizar();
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

        Label usuarioLabel = new Label("Acesso");
        usuarioLabel.getStyleClass().add("header-label");
        seletorUsuario = new ComboBox<>(FXCollections.observableArrayList(app.usuarios()));
        seletorUsuario.setValue(app.sessao().usuarioAtual());
        seletorUsuario.setPrefWidth(230);
        seletorUsuario.setOnAction(event -> {
            Usuario usuario = seletorUsuario.getValue();
            if (usuario == null) return;
            try {
                app.sessao().definirUsuario(usuario);
                atualizar();
            } catch (RuntimeException exception) {
                mostrarErro(exception);
            }
        });
        header.getChildren().addAll(usuarioLabel, seletorUsuario);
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
        seletorForma = new ComboBox<>(FXCollections.observableArrayList(FormaPagamento.values()));
        seletorForma.setValue(FormaPagamento.PIX);
        seletorForma.setMaxWidth(Double.MAX_VALUE);
        detalhesComanda.getChildren().addAll(
                caption("GARÇOM RESPONSÁVEL"), seletorGarcom,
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
        return detalhesComanda;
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
        TextField preco = campo("Preço (ex.: 12,50)");
        Button novo = new Button("Cadastrar produto");
        novo.getStyleClass().add("button-primary");
        novo.setOnAction(event -> executar(() -> app.catalogoService().cadastrarProduto(
                nome.getText(), decimal(preco.getText()))));
        HBox form = new HBox(10, nome, preco, novo);
        form.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().add(form);

        tabelaProdutos = new TableView<>();
        tabelaProdutos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaProdutos.getColumns().addAll(List.of(
                coluna("Produto", Produto::getNome, 2),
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
        cadastros.getTabs().addAll(aba("Mesas", painelCadastroMesas()),
                aba("Equipe", painelCadastroGarcons()), aba("Clientes", painelCadastroClientes()));
        return cadastros;
    }

    private Parent painelCadastroMesas() {
        VBox pane = managementPane();
        HBox form = new HBox(8);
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
        TextField matricula = campo("Matrícula");
        TextField nome = campo("Nome");
        ComboBox<Turno> turno = new ComboBox<>(FXCollections.observableArrayList(Turno.values()));
        turno.setPromptText("Turno");
        ComboBox<Usuario> usuario = new ComboBox<>(FXCollections.observableArrayList(
                app.usuarios().stream().filter(u -> u.getPerfil() == PerfilUsuario.GARCOM && u.isAtivo()).toList()));
        usuario.setPromptText("Usuário do sistema");
        Button cadastrar = new Button("Adicionar garçom");
        cadastrar.getStyleClass().add("button-primary");
        cadastrar.setOnAction(event -> executar(() -> app.catalogoService().cadastrarGarcom(
                matricula.getText(), nome.getText(), turno.getValue(), usuario.getValue())));
        HBox form = new HBox(8, matricula, nome, turno, usuario, cadastrar);
        tabelaGarcons = new TableView<>();
        tabelaGarcons.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaGarcons.getColumns().addAll(List.of(
                coluna("Matrícula", Garcom::getMatricula, 1),
                coluna("Nome", Garcom::getNome, 2),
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
        pane.getChildren().addAll(form, tabelaGarcons, inativar);
        return pane;
    }

    private Parent painelCadastroClientes() {
        VBox pane = managementPane();
        TextField nome = campo("Nome completo");
        TextField cpf = campo("CPF");
        TextField email = campo("E-mail");
        CheckBox consentimento = new CheckBox("Consentimento LGPD confirmado");
        Button cadastrar = new Button("Cadastrar cliente");
        cadastrar.getStyleClass().add("button-primary");
        cadastrar.setOnAction(event -> executar(() -> app.catalogoService().cadastrarCliente(
                new Cliente(nome.getText(), cpf.getText(), email.getText(), consentimento.isSelected()))));
        HBox form = new HBox(8, nome, cpf, email, consentimento, cadastrar);
        tabelaClientes = new TableView<>();
        tabelaClientes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabelaClientes.getColumns().addAll(List.of(
                coluna("Nome", Cliente::getNome, 2),
                coluna("CPF", Cliente::getCpf, 1),
                coluna("E-mail", Cliente::getEmail, 2)));
        VBox.setVgrow(tabelaClientes, Priority.ALWAYS);
        pane.getChildren().addAll(form, tabelaClientes);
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
        seletorProduto.setItems(FXCollections.observableArrayList(
                app.catalogoService().produtos().stream().filter(Produto::isAtivo).toList()));
        atualizarMesas();
        atualizarComanda();
        if (tabelaProdutos != null) tabelaProdutos.setItems(FXCollections.observableArrayList(app.catalogoService().produtos()));
        if (tabelaMesas != null) tabelaMesas.setItems(FXCollections.observableArrayList(app.catalogoService().mesas()));
        if (tabelaGarcons != null) tabelaGarcons.setItems(FXCollections.observableArrayList(app.catalogoService().garçons()));
        if (tabelaClientes != null) tabelaClientes.setItems(FXCollections.observableArrayList(app.catalogoService().clientes()));
        if (gerencia && relatorioLista != null) atualizarRelatorios();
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
                mesaSelecionada = mesa;
                atualizarComanda();
            });
            gradeMesas.getChildren().add(card);
        }
    }

    private void atualizarComanda() {
        detalhesComanda.getChildren().removeIf(node -> node.getStyleClass().contains("open-table-button"));
        itensComanda.getChildren().clear();
        if (mesaSelecionada == null) {
            tituloDetalhes.setText("Selecione uma mesa");
            estadoDetalhes.setText("Escolha um card para começar");
            totalDetalhes.setText(moeda.format(BigDecimal.ZERO));
            exibirAcoesComanda(false, false);
            return;
        }
        tituloDetalhes.setText("Mesa " + mesaSelecionada.getNumero());
        Comanda comanda = app.comandaService().abertaNaMesa(mesaSelecionada.getNumero()).orElse(null);
        if (comanda == null) {
            estadoDetalhes.setText(mesaSelecionada.isAtivo() ? "LIVRE" : "INATIVA");
            totalDetalhes.setText(moeda.format(BigDecimal.ZERO));
            seletorGarcom.setDisable(!mesaSelecionada.isAtivo() || !podeAbrir());
            seletorProduto.setDisable(true);
            quantidade.setDisable(true);
            adicionarItemButton.setDisable(true);
            exibirAcoesComanda(false, false);
            if (mesaSelecionada.isAtivo()) {
                Button abrir = new Button("Abrir comanda");
                abrir.getStyleClass().addAll("button-primary", "open-table-button");
                abrir.setMaxWidth(Double.MAX_VALUE);
                abrir.setDisable(!podeAbrir());
                abrir.setOnAction(event -> executar(() -> {
                    Garcom garcom = seletorGarcom.getValue();
                    if (garcom == null) throw new IllegalArgumentException("Selecione o garçom responsável.");
                    app.comandaService().abrir(mesaSelecionada.getNumero(), garcom.getMatricula());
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
                linha.getChildren().addAll(nomes, spacer(), subtotal);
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

    private void executar(Runnable acao) {
        try {
            acao.run();
            app.persistir();
            atualizar();
        } catch (RuntimeException exception) {
            mostrarErro(exception);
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
        coluna.setPrefWidth(proporcao * 120);
        return coluna;
    }

    private static Tab aba(String titulo, Parent conteudo) {
        Tab tab = new Tab(titulo, conteudo);
        tab.setClosable(false);
        return tab;
    }

    private static VBox managementPane() {
        VBox pane = new VBox(14);
        pane.setPadding(new Insets(24));
        pane.getStyleClass().add("management-pane");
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
