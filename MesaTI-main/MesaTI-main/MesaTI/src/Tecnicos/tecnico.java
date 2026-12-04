package Tecnicos;

import dao.TecnicoDAO;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import modelo.TecnicoModelo;
import util.Ui;

/** Administración de técnicos: lista, alta, edición y baja. */
public class tecnico extends JInternalFrame {

    private static final String[] ESPECIALIDADES = {"Hardware", "Software", "Red", "General"};

    private final TecnicoDAO tecnicoDAO = new TecnicoDAO();
    private List<TecnicoModelo> listaActual = new ArrayList<>();
    private Integer idSeleccionado = null;
    private boolean cargando = false;

    private JTextField txtNombre;
    private JComboBox<String> cmbEspecialidad;
    private JCheckBox chkActivo;
    private JTable tabla;
    private DefaultTableModel modeloTabla;

    public tecnico() {
        super("Técnicos", true, true, false, true);
        construirUI();
        cargarTabla();
    }

    private void construirUI() {
        txtNombre = new JTextField(24);
        cmbEspecialidad = new JComboBox<>(ESPECIALIDADES);
        chkActivo = new JCheckBox("Activo", true);

        JPanel form = new JPanel(new java.awt.GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Datos del técnico"));
        Ui.agregarFila(form, 0, "Nombre:", txtNombre);
        Ui.agregarFila(form, 1, "Especialidad:", cmbEspecialidad);
        Ui.agregarFila(form, 2, "", chkActivo);

        modeloTabla = Ui.modeloNoEditable("ID", "Nombre", "Especialidad", "Activo");
        tabla = new JTable(modeloTabla);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(40);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(240);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(60);
        tabla.setPreferredScrollableViewportSize(new Dimension(520, 170));
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !cargando) {
                mostrarSeleccion();
            }
        });

        JButton btnNuevo = new JButton("Nuevo");
        JButton btnGuardar = new JButton("Guardar");
        JButton btnEliminar = new JButton("Eliminar");
        btnNuevo.addActionListener(e -> limpiar());
        btnGuardar.addActionListener(e -> guardar());
        btnEliminar.addActionListener(e -> eliminar());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        botones.add(btnNuevo);
        botones.add(btnGuardar);
        botones.add(btnEliminar);

        JPanel contenido = new JPanel(new BorderLayout(0, 6));
        contenido.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        contenido.add(form, BorderLayout.NORTH);
        contenido.add(new JScrollPane(tabla), BorderLayout.CENTER);
        contenido.add(botones, BorderLayout.SOUTH);

        setContentPane(contenido);
        pack();
    }

    private void cargarTabla() {
        cargando = true;
        try {
            listaActual = tecnicoDAO.listar();
            Ui.reiniciarSeleccion(tabla);
            modeloTabla.setRowCount(0);
            for (TecnicoModelo t : listaActual) {
                modeloTabla.addRow(new Object[]{
                    t.getId(), t.getNombre(), t.getEspecialidad(), t.isActivo() ? "Sí" : "No"});
            }
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo cargar la lista de técnicos:\n" + ex.getMessage());
        } finally {
            cargando = false;
        }
    }

    private void mostrarSeleccion() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        TecnicoModelo t = listaActual.get(tabla.convertRowIndexToModel(fila));
        idSeleccionado = t.getId();
        txtNombre.setText(t.getNombre());
        cmbEspecialidad.setSelectedItem(t.getEspecialidad());
        chkActivo.setSelected(t.isActivo());
    }

    private void limpiar() {
        idSeleccionado = null;
        txtNombre.setText("");
        cmbEspecialidad.setSelectedIndex(0);
        chkActivo.setSelected(true);
        tabla.clearSelection();
        txtNombre.requestFocusInWindow();
    }

    private void guardar() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            Ui.error(this, "Escribe el nombre del técnico.");
            return;
        }
        if (nombre.length() > 100) {
            Ui.error(this, "El nombre no puede pasar de 100 caracteres.");
            return;
        }

        TecnicoModelo t = new TecnicoModelo();
        t.setNombre(nombre);
        t.setEspecialidad((String) cmbEspecialidad.getSelectedItem());
        t.setActivo(chkActivo.isSelected());

        boolean esNuevo = (idSeleccionado == null);
        try {
            boolean ok;
            if (esNuevo) {
                ok = tecnicoDAO.insertar(t);
            } else {
                t.setId(idSeleccionado);
                ok = tecnicoDAO.actualizar(t);
            }
            if (ok) {
                Ui.info(this, esNuevo ? "Técnico registrado." : "Técnico actualizado.");
                cargarTabla();
                limpiar();
            } else {
                Ui.error(this, "No se guardó ningún cambio.");
            }
        } catch (SQLException ex) {
            Ui.error(this, "Error de base de datos:\n" + ex.getMessage());
        }
    }

    private void eliminar() {
        if (idSeleccionado == null) {
            Ui.error(this, "Selecciona un técnico de la tabla.");
            return;
        }
        if (!Ui.confirmar(this, "¿Eliminar al técnico \"" + txtNombre.getText() + "\"?")) {
            return;
        }
        try {
            if (tecnicoDAO.eliminar(idSeleccionado)) {
                Ui.info(this, "Técnico eliminado.");
                cargarTabla();
                limpiar();
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            Ui.error(this, "No se puede eliminar: el técnico tiene incidentes asignados.\n"
                    + "Desmarca \"Activo\" para que deje de aparecer al asignar incidentes.");
        } catch (SQLException ex) {
            Ui.error(this, "Error de base de datos:\n" + ex.getMessage());
        }
    }
}
