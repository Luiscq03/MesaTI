package Reporte;

import dao.IncidenteDAO;
import dao.ReporteDAO;
import dao.TecnicoDAO;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import modelo.IncidenteModelo;
import modelo.TecnicoModelo;
import util.Ui;

/**
 * Reporte de incidentes: resumen por estado y categoría, tabla con filtros,
 * cambio de estado, asignación de técnico y exportación a CSV.
 */
public class reporte extends JInternalFrame {

    private static final String TODOS = "Todos";
    private static final String SIN_TECNICO = "(sin asignar)";

    private final IncidenteDAO incidenteDAO = new IncidenteDAO();
    private final ReporteDAO reporteDAO = new ReporteDAO();
    private final TecnicoDAO tecnicoDAO = new TecnicoDAO();

    private boolean cargando = false;

    private JPanel resumen;
    private JLabel lblEstados;
    private JLabel lblCategorias;
    private JComboBox<String> cmbFiltroEstado;
    private JComboBox<String> cmbFiltroCategoria;
    private JComboBox<String> cmbNuevoEstado;
    private JComboBox<Object> cmbTecnico;
    private JTable tabla;
    private DefaultTableModel modeloTabla;
    private JTextArea txtDescripcion;

    public reporte() {
        super("Reporte de incidentes", true, true, true, true);
        construirUI();
        cargarTecnicos();
        refrescar();
    }

    // ------------------------------------------------------------------ UI

    private void construirUI() {
        // Resumen
        lblEstados = new JLabel(" ");
        lblCategorias = new JLabel(" ");
        resumen = new JPanel(new java.awt.GridLayout(2, 1));
        resumen.setBorder(BorderFactory.createTitledBorder("Resumen"));
        resumen.add(lblEstados);
        resumen.add(lblCategorias);

        // Filtros
        cmbFiltroEstado = new JComboBox<>(conTodos(IncidenteModelo.ESTADOS));
        cmbFiltroCategoria = new JComboBox<>(conTodos(IncidenteModelo.CATEGORIAS));
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnExportar = new JButton("Exportar CSV");
        cmbFiltroEstado.addActionListener(e -> {
            if (!cargando) {
                refrescar();
            }
        });
        cmbFiltroCategoria.addActionListener(e -> {
            if (!cargando) {
                refrescar();
            }
        });
        btnActualizar.addActionListener(e -> {
            cargarTecnicos();
            refrescar();
        });
        btnExportar.addActionListener(e -> exportarCsv());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtros.add(new JLabel("Estado:"));
        filtros.add(cmbFiltroEstado);
        filtros.add(new JLabel("Categoría:"));
        filtros.add(cmbFiltroCategoria);
        filtros.add(btnActualizar);
        filtros.add(btnExportar);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(resumen, BorderLayout.NORTH);
        norte.add(filtros, BorderLayout.SOUTH);

        // Tabla
        modeloTabla = Ui.modeloNoEditable("ID", "Título", "Categoría", "Estado", "Fecha", "Técnico");
        tabla = new JTable(modeloTabla);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(40);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(260);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(90);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(90);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(150);
        tabla.setPreferredScrollableViewportSize(new Dimension(780, 190));
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !cargando) {
                mostrarDetalle();
            }
        });

        // Detalle + acciones
        txtDescripcion = new JTextArea(4, 40);
        txtDescripcion.setEditable(false);
        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        JScrollPane scrollDescripcion = new JScrollPane(txtDescripcion);
        scrollDescripcion.setBorder(BorderFactory.createTitledBorder("Descripción del incidente seleccionado"));

        cmbNuevoEstado = new JComboBox<>(IncidenteModelo.ESTADOS);
        cmbTecnico = new JComboBox<>();
        JButton btnEstado = new JButton("Aplicar estado");
        JButton btnAsignar = new JButton("Asignar técnico");
        btnEstado.addActionListener(e -> aplicarEstado());
        btnAsignar.addActionListener(e -> asignarTecnico());

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        acciones.add(new JLabel("Estado:"));
        acciones.add(cmbNuevoEstado);
        acciones.add(btnEstado);
        acciones.add(new JLabel("   Técnico:"));
        acciones.add(cmbTecnico);
        acciones.add(btnAsignar);

        JPanel sur = new JPanel(new BorderLayout());
        sur.add(scrollDescripcion, BorderLayout.CENTER);
        sur.add(acciones, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout(0, 6));
        contenido.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        contenido.add(norte, BorderLayout.NORTH);
        contenido.add(new JScrollPane(tabla), BorderLayout.CENTER);
        contenido.add(sur, BorderLayout.SOUTH);

        setContentPane(contenido);
        pack();
    }

    private static String[] conTodos(String[] valores) {
        String[] r = new String[valores.length + 1];
        r[0] = TODOS;
        System.arraycopy(valores, 0, r, 1, valores.length);
        return r;
    }

    // --------------------------------------------------------------- datos

    private void cargarTecnicos() {
        Object seleccionado = cmbTecnico.getSelectedItem();
        cmbTecnico.removeAllItems();
        cmbTecnico.addItem(SIN_TECNICO);
        try {
            for (TecnicoModelo t : tecnicoDAO.listar()) {
                cmbTecnico.addItem(t);
            }
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo cargar la lista de técnicos:\n" + ex.getMessage());
        }
        if (seleccionado != null) {
            cmbTecnico.setSelectedItem(seleccionado);
        }
    }

    /** Recarga resumen y tabla respetando los filtros; conserva la selección si sigue visible. */
    private void refrescar() {
        Integer idPrevio = idSeleccionado();
        cargando = true;
        try {
            actualizarResumen();
            List<Object[]> filas = reporteDAO.listar(valorFiltro(cmbFiltroEstado), valorFiltro(cmbFiltroCategoria));
            Ui.reiniciarSeleccion(tabla);
            modeloTabla.setRowCount(0);
            for (Object[] fila : filas) {
                modeloTabla.addRow(fila);
            }
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo cargar el reporte:\n" + ex.getMessage());
        } finally {
            cargando = false;
        }

        if (idPrevio == null || !seleccionarId(idPrevio)) {
            limpiarDetalle();
        }
    }

    private void actualizarResumen() throws SQLException {
        Map<String, Integer> porEstado = incidenteDAO.contarPorEstado();
        int total = 0;
        StringBuilder sbEstados = new StringBuilder();
        for (Map.Entry<String, Integer> e : porEstado.entrySet()) {
            total += e.getValue();
            sbEstados.append("   |   ").append(e.getKey()).append(": ").append(e.getValue());
        }
        lblEstados.setText("Total: " + total + sbEstados);

        StringBuilder sbCategorias = new StringBuilder("Por categoría");
        String separador = ":  ";
        for (Map.Entry<String, Integer> e : reporteDAO.contarPorCategoria().entrySet()) {
            sbCategorias.append(separador).append(e.getKey()).append(" ").append(e.getValue());
            separador = "   |   ";
        }
        lblCategorias.setText(sbCategorias.toString());
        resumen.revalidate();
    }

    private static String valorFiltro(JComboBox<String> combo) {
        String valor = (String) combo.getSelectedItem();
        return (valor == null || TODOS.equals(valor)) ? null : valor;
    }

    // ----------------------------------------------------------- selección

    private Integer idSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        return (Integer) modeloTabla.getValueAt(tabla.convertRowIndexToModel(fila), 0);
    }

    private boolean seleccionarId(int id) {
        for (int m = 0; m < modeloTabla.getRowCount(); m++) {
            if (((Integer) modeloTabla.getValueAt(m, 0)) == id) {
                int v = tabla.convertRowIndexToView(m);
                tabla.setRowSelectionInterval(v, v);   // dispara mostrarDetalle()
                return true;
            }
        }
        return false;
    }

    private void limpiarDetalle() {
        txtDescripcion.setText("");
        cmbNuevoEstado.setSelectedIndex(0);
        cmbTecnico.setSelectedIndex(0);
    }

    private void mostrarDetalle() {
        Integer id = idSeleccionado();
        if (id == null) {
            limpiarDetalle();
            return;
        }
        try {
            IncidenteModelo inc = incidenteDAO.buscarPorId(id);
            if (inc == null) {
                limpiarDetalle();
                return;
            }
            txtDescripcion.setText(inc.getDescripcion());
            txtDescripcion.setCaretPosition(0);
            cmbNuevoEstado.setSelectedItem(inc.getEstado());

            cmbTecnico.setSelectedIndex(0);
            if (inc.getIdTecnico() != null) {
                for (int i = 1; i < cmbTecnico.getItemCount(); i++) {
                    Object item = cmbTecnico.getItemAt(i);
                    if (item instanceof TecnicoModelo && ((TecnicoModelo) item).getId() == inc.getIdTecnico()) {
                        cmbTecnico.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo leer el incidente:\n" + ex.getMessage());
        }
    }

    // ------------------------------------------------------------ acciones

    private void aplicarEstado() {
        Integer id = idSeleccionado();
        if (id == null) {
            Ui.error(this, "Selecciona un incidente de la tabla.");
            return;
        }
        try {
            incidenteDAO.actualizarEstado(id, (String) cmbNuevoEstado.getSelectedItem());
            refrescar();
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo cambiar el estado:\n" + ex.getMessage());
        }
    }

    private void asignarTecnico() {
        Integer id = idSeleccionado();
        if (id == null) {
            Ui.error(this, "Selecciona un incidente de la tabla.");
            return;
        }
        Object elegido = cmbTecnico.getSelectedItem();
        Integer idTecnico = null;
        if (elegido instanceof TecnicoModelo) {
            TecnicoModelo t = (TecnicoModelo) elegido;
            if (!t.isActivo()) {
                Ui.error(this, "Ese técnico está inactivo. Elige otro o actívalo en la ventana Técnicos.");
                return;
            }
            idTecnico = t.getId();
        }
        try {
            incidenteDAO.asignarTecnico(id, idTecnico);
            refrescar();
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo asignar el técnico:\n" + ex.getMessage());
        }
    }

    /** Guarda en un .csv las filas que se ven ahora en la tabla (con filtros y orden). */
    private void exportarCsv() {
        if (tabla.getRowCount() == 0) {
            Ui.error(this, "No hay datos para exportar.");
            return;
        }
        JFileChooser selector = new JFileChooser();
        selector.setSelectedFile(new File("reporte_incidentes.csv"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File archivo = selector.getSelectedFile();
        if (!archivo.getName().toLowerCase().endsWith(".csv")) {
            archivo = new File(archivo.getParentFile(), archivo.getName() + ".csv");
        }
        if (archivo.exists() && !Ui.confirmar(this, "El archivo ya existe. ¿Reemplazarlo?")) {
            return;
        }

        StringBuilder sb = new StringBuilder("\uFEFF");   // BOM para que Excel lea bien las tildes
        for (int c = 0; c < modeloTabla.getColumnCount(); c++) {
            sb.append(c > 0 ? "," : "").append(csv(modeloTabla.getColumnName(c)));
        }
        sb.append("\r\n");
        for (int v = 0; v < tabla.getRowCount(); v++) {
            int m = tabla.convertRowIndexToModel(v);
            for (int c = 0; c < modeloTabla.getColumnCount(); c++) {
                sb.append(c > 0 ? "," : "").append(csv(String.valueOf(modeloTabla.getValueAt(m, c))));
            }
            sb.append("\r\n");
        }

        try {
            Files.write(archivo.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            Ui.info(this, "Reporte exportado en:\n" + archivo.getAbsolutePath());
        } catch (IOException ex) {
            Ui.error(this, "No se pudo guardar el archivo:\n" + ex.getMessage());
        }
    }

    private static String csv(String valor) {
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
