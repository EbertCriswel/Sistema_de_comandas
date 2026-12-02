package com.comandas.ui;

import com.comandas.domain.enums.*;
import com.comandas.domain.model.*;
import com.comandas.seed.DataSeeder;
import com.comandas.seed.DataSeeder.Aplicacao;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Interface de demonstração Swing; regras e autorização permanecem nos serviços/domínio.
 */
public final class SistemaComandasApp extends JFrame {
    private final Aplicacao app;
    private final JComboBox<Usuario> seletorUsuario;
    private final JComboBox<Mesa> seletorMesa;
    private final JComboBox<Garcom> seletorGarcom;
    private final JComboBox<Comanda> seletorComanda;
    private final JComboBox<Produto> seletorProduto;
    private final DefaultTableModel mesasModel = modelo("Mesa", "Local", "Estado", "Comanda/total");
    private final JPanel mesasCards = new JPanel(new GridLayout(0, 4, 12, 12));
    private final DefaultTableModel comandasModel = modelo("ID", "Mesa", "Garçom", "Estado", "Total", "Pagamento");
    private final DefaultTableModel produtosModel = modelo("ID", "Produto", "Preço", "Ativo");
    private final DefaultTableModel relatorioModel = modelo("Indicador", "Valor");
    private final JTextArea auditoriaArea = new JTextArea();
    private final JLabel status = new JLabel("Pronto");

    private static DefaultTableModel modelo(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    public SistemaComandasApp(Aplicacao app) {
        super("Sistema de Comandas — Demonstração");
        this.app = app;
        this.seletorUsuario = new JComboBox<>(app.usuarios().toArray(Usuario[]::new));
        this.seletorUsuario.setSelectedItem(app.sessao().usuarioAtual());
        this.seletorMesa = new JComboBox<>(app.catalogoService().mesas().toArray(Mesa[]::new));
        this.seletorGarcom = new JComboBox<>(app.catalogoService().garçons().toArray(Garcom[]::new));
        this.seletorComanda = new JComboBox<>();
        this.seletorProduto = new JComboBox<>();
        app.catalogoService().produtos().stream().filter(Produto::isAtivo).forEach(seletorProduto::addItem);
        montar();
    }

    private void montar() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1180, 760);
        setLocationRelativeTo(null);
        try {
            for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels())
                if (i.getName().equals("Nimbus")) {
                    UIManager.setLookAndFeel(i.getClassName());
                    break;
                }
        } catch (Exception ignored) {
            System.err.println("Não foi possível aplicar o tema Nimbus: " + ignored.getMessage());
        }
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        root.setBackground(new Color(245, 247, 250));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("COMANDAS  /  OPERAÇÃO");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(32, 54, 76));
        JPanel identity = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        identity.setOpaque(false);
        identity.add(new JLabel("Usuário de demonstração:"));
        identity.add(seletorUsuario);
        seletorUsuario.addActionListener(e -> {
            if (seletorUsuario.getSelectedItem() instanceof Usuario u) {
                try {
                    app.sessao().definirUsuario(u);
                    informar("Perfil ativo: " + u.getPerfil());
                } catch (RuntimeException ex) {
                    erro(ex);
                }
            }
        });
        header.add(title, BorderLayout.WEST);
        header.add(identity, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Operação", painelOperacao());
        tabs.addTab("Mesas", painelMesas());
        tabs.addTab("Cadastros", painelCadastros());
        tabs.addTab("Relatórios e auditoria", painelRelatorios());
        root.add(tabs, BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));
        root.add(status, BorderLayout.SOUTH);
        setContentPane(root);
        atualizar();
    }

    private JPanel painelOperacao() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Mesa:"));
        controls.add(seletorMesa);
        controls.add(new JLabel("Garçom:"));
        controls.add(seletorGarcom);
        JButton abrir = botao("Abrir comanda");
        abrir.addActionListener(e -> executar(() -> {
            Mesa m = (Mesa) seletorMesa.getSelectedItem();
            Garcom g = (Garcom) seletorGarcom.getSelectedItem();
            app.comandaService().abrir(m.getNumero(), g.getMatricula());
            atualizar();
        }));
        controls.add(abrir);
        p.add(controls, BorderLayout.NORTH);
        JTable table = new JTable(comandasModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addItem = botao("Lançar item"), registrar = botao("Registrar pagamento"), confirmar = botao("Confirmar pagamento"), fechar = botao("Fechar"), cancelar = botao("Cancelar");
        actions.add(new JLabel("Produto:"));
        actions.add(seletorProduto);
        JSpinner qtd = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        actions.add(new JLabel("Qtd.:"));
        actions.add(qtd);
        actions.add(addItem);
        addItem.addActionListener(e -> executar(() -> {
            Comanda c = selecionada(table);
            if (c != null) {
                Pedido pedido = app.comandaService().adicionarPedido(c.getId());
                Produto prod = (Produto) seletorProduto.getSelectedItem();
                app.comandaService().adicionarItem(c.getId(), pedido.getId(), prod.getId(), (Integer) qtd.getValue());
                atualizar();
            }
        }));
        registrar.addActionListener(e -> executar(() -> {
            Comanda c = selecionada(table);
            if (c != null) {
                String raw = JOptionPane.showInputDialog(this, "Valor exato: " + c.calcularTotal(), "Registrar pagamento", JOptionPane.QUESTION_MESSAGE);
                if (raw != null)
                    app.comandaService().registrarPagamento(c.getId(), (FormaPagamento) JOptionPane.showInputDialog(this, "Forma de pagamento", "Pagamento", JOptionPane.QUESTION_MESSAGE, null, FormaPagamento.values(), FormaPagamento.PIX), new BigDecimal(raw.replace(',', '.')));
                atualizar();
            }
        }));
        confirmar.addActionListener(e -> executar(() -> {
            Comanda c = selecionada(table);
            if (c != null) {
                app.comandaService().confirmarPagamento(c.getId());
                atualizar();
            }
        }));
        fechar.addActionListener(e -> executar(() -> {
            Comanda c = selecionada(table);
            if (c != null) {
                app.comandaService().fechar(c.getId());
                atualizar();
            }
        }));
        cancelar.addActionListener(e -> executar(() -> {
            Comanda c = selecionada(table);
            if (c != null) {
                String motivo = JOptionPane.showInputDialog(this, "Motivo obrigatório para cancelamento:");
                if (motivo != null) {
                    app.comandaService().cancelar(c.getId(), motivo);
                    atualizar();
                }
            }
        }));
        actions.add(registrar);
        actions.add(confirmar);
        actions.add(fechar);
        actions.add(cancelar);
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private Comanda selecionada(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            informar("Selecione uma comanda na tabela.");
            return null;
        }
        UUID id = (UUID) table.getValueAt(row, 0);
        return app.comandaService().listar().stream().filter(c -> c.getId().equals(id)).findFirst().orElse(null);
    }

    private JPanel painelMesas() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));
        JLabel note = new JLabel("Estado derivado: LIVRE / OCUPADA / INATIVA");
        note.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        p.add(note, BorderLayout.NORTH);
        mesasCards.setBackground(new Color(245, 247, 250));
        p.add(new JScrollPane(mesasCards), BorderLayout.CENTER);
        return p;
    }

    private JPanel painelCadastros() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));
        JTable table = new JTable(produtosModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        JPanel produtos = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField nome = new JTextField(12), preco = new JTextField(7);
        JButton adicionar = botao("Novo produto"), alterar = botao("Alterar preço"), inativar = botao("Inativar produto");
        JButton novaMesa = botao("Nova mesa"), novoGarcom = botao("Novo garçom"), novoCliente = botao("Novo cliente");
        JButton inativarMesa = botao("Inativar mesa selecionada"), inativarGarcom = botao("Inativar garçom selecionado");
        produtos.add(new JLabel("Nome:"));
        produtos.add(nome);
        produtos.add(new JLabel("Preço:"));
        produtos.add(preco);
        produtos.add(adicionar);
        produtos.add(alterar);
        produtos.add(inativar);
        JPanel cadastros = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cadastros.add(novaMesa);
        cadastros.add(novoGarcom);
        cadastros.add(novoCliente);
        cadastros.add(inativarMesa);
        cadastros.add(inativarGarcom);
        actions.add(produtos);
        actions.add(cadastros);
        adicionar.addActionListener(e -> executar(() -> {
            app.catalogoService().cadastrarProduto(nome.getText(), new BigDecimal(preco.getText().replace(',', '.')));
            nome.setText("");
            preco.setText("");
            atualizar();
        }));
        alterar.addActionListener(e -> executar(() -> {
            Produto prod = produtoSelecionado(table);
            if (prod != null)
                app.catalogoService().alterarPreco(prod.getId(), new BigDecimal(preco.getText().replace(',', '.')));
            atualizar();
        }));
        inativar.addActionListener(e -> executar(() -> {
            Produto prod = produtoSelecionado(table);
            if (prod != null) app.catalogoService().inativarProduto(prod.getId());
            atualizar();
        }));
        inativarMesa.addActionListener(e -> executar(() -> {
            Mesa m = (Mesa) seletorMesa.getSelectedItem();
            if (m != null) app.catalogoService().inativarMesa(m.getNumero());
            atualizar();
        }));
        inativarGarcom.addActionListener(e -> executar(() -> {
            Garcom g = (Garcom) seletorGarcom.getSelectedItem();
            if (g != null) app.catalogoService().inativarGarcom(g.getMatricula());
            atualizar();
        }));
        novaMesa.addActionListener(e -> executar(() -> {
            String local = JOptionPane.showInputDialog(this, "Localização da mesa:");
            if (local == null) return;
            String capacidade = JOptionPane.showInputDialog(this, "Capacidade:");
            if (capacidade == null) return;
            String numero = JOptionPane.showInputDialog(this, "Número da mesa:");
            if (numero == null) return;
            app.catalogoService().cadastrarMesa(new Mesa(Integer.parseInt(numero), local, Integer.parseInt(capacidade)));
            atualizar();
        }));
        novoGarcom.addActionListener(e -> executar(() -> {
            java.util.List<Usuario> usuariosGarcom = app.usuarios().stream()
                    .filter(u -> u.getPerfil() == PerfilUsuario.GARCOM && u.isAtivo()).toList();
            if (usuariosGarcom.isEmpty()) throw new IllegalStateException("Não há usuário ativo com perfil GARCOM.");
            String matricula = JOptionPane.showInputDialog(this, "Matrícula:");
            if (matricula == null) return;
            String nomeGarcom = JOptionPane.showInputDialog(this, "Nome do garçom:");
            if (nomeGarcom == null) return;
            Turno turno = (Turno) JOptionPane.showInputDialog(this, "Turno:", "Novo garçom",
                    JOptionPane.QUESTION_MESSAGE, null, Turno.values(), Turno.MANHA);
            if (turno == null) return;
            Usuario usuario = (Usuario) JOptionPane.showInputDialog(this, "Usuário GARCOM:",
                    "Novo garçom", JOptionPane.QUESTION_MESSAGE, null,
                    usuariosGarcom.toArray(Usuario[]::new), usuariosGarcom.get(0));
            if (usuario == null) return;
            app.catalogoService().cadastrarGarcom(matricula, nomeGarcom, turno, usuario);
            atualizar();
        }));
        novoCliente.addActionListener(e -> executar(() -> {
            String nomeCliente = JOptionPane.showInputDialog(this, "Nome do cliente:");
            if (nomeCliente == null) return;
            String cpf = JOptionPane.showInputDialog(this, "CPF (11 dígitos):");
            if (cpf == null) return;
            String email = JOptionPane.showInputDialog(this, "E-mail:");
            if (email == null) return;
            int consentimento = JOptionPane.showConfirmDialog(this,
                    "O cliente consente com o tratamento de dados para cadastro?",
                    "Consentimento LGPD", JOptionPane.YES_NO_OPTION);
            app.catalogoService().cadastrarCliente(new Cliente(nomeCliente, cpf, email,
                    consentimento == JOptionPane.YES_OPTION));
            atualizar();
        }));
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private Produto produtoSelecionado(JTable t) {
        int r = t.getSelectedRow();
        if (r < 0) {
            informar("Selecione um produto.");
            return null;
        }
        UUID id = (UUID) t.getValueAt(r, 0);
        return app.catalogoService().produtos().stream().filter(x -> x.getId().equals(id)).findFirst().orElse(null);
    }

    private JPanel painelRelatorios() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refresh = botao("Atualizar relatório");
        top.add(new JLabel("Relatórios consideram comandas fechadas no período atual."));
        top.add(refresh);
        p.add(top, BorderLayout.NORTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(new JTable(relatorioModel)), new JScrollPane(auditoriaArea));
        split.setResizeWeight(.45);
        p.add(split, BorderLayout.CENTER);
        auditoriaArea.setEditable(false);
        refresh.addActionListener(e -> executar(this::atualizarRelatorios));
        return p;
    }

    private void atualizar() {
        mesasModel.setRowCount(0);
        mesasCards.removeAll();
        for (Mesa m : app.catalogoService().mesas()) {
            var c = app.comandaService().abertaNaMesa(m.getNumero()).orElse(null);
            EstadoMesa estado = m.estado(c != null);
            String total = c == null ? "—" : "R$ " + c.calcularTotal();
            mesasModel.addRow(new Object[]{m.getNumero(), m.getLocalizacao(), estado, total});
            JPanel card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(estado == EstadoMesa.OCUPADA
                            ? new Color(217, 119, 6) : estado == EstadoMesa.INATIVA
                            ? new Color(148, 163, 184) : new Color(22, 163, 74)),
                    BorderFactory.createEmptyBorder(12, 14, 12, 14)));
            card.setBackground(estado == EstadoMesa.OCUPADA
                    ? new Color(255, 247, 237) : estado == EstadoMesa.INATIVA
                    ? new Color(241, 245, 249) : new Color(240, 253, 244));
            JLabel titulo = new JLabel("Mesa " + m.getNumero());
            titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));
            card.add(titulo);
            card.add(Box.createVerticalStrut(6));
            card.add(new JLabel(m.getLocalizacao() + " • " + m.getCapacidade() + " lugares"));
            card.add(new JLabel(estado.toString()));
            card.add(new JLabel(total));
            mesasCards.add(card);
        }
        mesasCards.revalidate();
        mesasCards.repaint();
        comandasModel.setRowCount(0);
        seletorComanda.removeAllItems();
        for (Comanda c : app.comandaService().listar()) {
            comandasModel.addRow(new Object[]{c.getId(), c.getMesa().getNumero(), c.getGarcom().getNome(), c.getStatus(), c.calcularTotal(), c.getPagamento().map(x -> x.getSituacao().toString()).orElse("—")});
            seletorComanda.addItem(c);
        }
        produtosModel.setRowCount(0);
        for (Produto x : app.catalogoService().produtos())
            produtosModel.addRow(new Object[]{x.getId(), x.getNome(), x.getPreco(), x.isAtivo() ? "Sim" : "Não"});
        atualizarRelatorios();
    }

    private void atualizarRelatorios() {
        relatorioModel.setRowCount(0);
        auditoriaArea.setText("");
        PerfilUsuario perfil = app.sessao().usuarioAtual().getPerfil();
        if (perfil != PerfilUsuario.GERENTE && perfil != PerfilUsuario.ADMIN) {
            relatorioModel.addRow(new Object[]{"Acesso", "Relatórios disponíveis somente para GERENTE ou ADMIN."});
            auditoriaArea.setText("Acesso restrito a GERENTE ou ADMIN.");
            return;
        }
        Instant inicio = LocalDate.now().withDayOfYear(1).atStartOfDay(ZoneId.systemDefault()).toInstant(), fim = Instant.now();
        BigDecimal total = app.relatorioService().faturamento(inicio, fim);
        relatorioModel.addRow(new Object[]{"Faturamento desde início do ano", "R$ " + total});
        app.relatorioService().desempenhoGarcom(inicio, fim).forEach((mat, valor) -> relatorioModel.addRow(new Object[]{"Garçom " + mat, "R$ " + valor}));
        app.relatorioService().produtosMaisVendidos(inicio, fim).forEach((id, q) -> {
            String nome = app.catalogoService().produtos().stream().filter(x -> x.getId().equals(id)).map(Produto::getNome).findFirst().orElse("Produto");
            relatorioModel.addRow(new Object[]{"Unidades — " + nome, q});
        });
        StringBuilder text = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
        app.relatorioService().auditoria().forEach(l -> text.append(fmt.format(l.getQuando())).append(" | ").append(l.getUsuario().getNome()).append(" | ").append(l.getAcao()).append(" | ").append(l.getResumo()).append('\n'));
        auditoriaArea.setText(text.toString());
    }

    private static JButton botao(String t) {
        return new JButton(t);
    }

    private void executar(Runnable acao) {
        try {
            acao.run();
            app.persistir();
        } catch (RuntimeException ex) {
            erro(ex);
        }
    }

    private void erro(RuntimeException e) {
        informar(e.getMessage() == null ? "Falha ao executar ação." : e.getMessage());
    }

    private void informar(String msg) {
        status.setText(msg);
        if (!msg.startsWith("Perfil"))
            JOptionPane.showMessageDialog(this, msg, "Sistema de Comandas", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SistemaComandasApp(DataSeeder.criarPersistente()).setVisible(true));
    }
}
