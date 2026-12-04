package Usuario;

import dao.UsuarioDAO;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import modelo.UsuarioModelo;
import util.Ui;

/** Administración de usuarios del sistema: lista, alta, edición y baja. */
public class usuario extends JInternalFrame {

    private static final String[] ROLES = {"ADMIN", "USUARIO"};
    private static final int LARGO_MINIMO_CLAVE = 4;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private List<UsuarioModelo> listaActual = new ArrayList<>();
    private Integer idSeleccionado = null;
    private boolean cargando = false;

    private JTextField txtUsuario;
    private JTextField txtNombre;
    private JPasswordField txtContrasenia;
    private JComboBox<String> cmbRol;
    private JCheckBox chkActivo;
    private JTable tabla;
    private DefaultTableModel modeloTabla;

    public usuario() {
        super("Usuarios", true, true, false, true);
        construirUI();
        cargarTabla();
    }

    private void construirUI() {
        txtUsuario = new JTextField(20);
        txtNombre = new JTextField(20);
        txtContrasenia = new JPasswordField(20);
        cmbRol = new JComboBox<>(ROLES);
        cmbRol.setSelectedItem("USUARIO");   // por seguridad, un usuario nuevo no nace como ADMIN
        chkActivo = new JCheckBox("Activo", true);

        JLabel pista = new JLabel("Al editar, déjala vacía para no cambiar la contraseña.");
        pista.setFont(pista.getFont().deriveFont(Font.ITALIC, 11f));

        JPanel form = new JPanel(new java.awt.GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Datos del usuario"));
        Ui.agregarFila(form, 0, "Usuario:", txtUsuario);
        Ui.agregarFila(form, 1, "Nombre:", txtNombre);
        Ui.agregarFila(form, 2, "Contraseña:", txtContrasenia);
        Ui.agregarFila(form, 3, "", pista);
        Ui.agregarFila(form, 4, "Rol:", cmbRol);
        Ui.agregarFila(form, 5, "", chkActivo);

        modeloTabla = Ui.modeloNoEditable("ID", "Usuario", "Nombre", "Rol", "Activo");
        tabla = new JTable(modeloTabla);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(40);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(200);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(80);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(60);
        tabla.setPreferredScrollableViewportSize(new Dimension(560, 130));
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
            listaActual = usuarioDAO.listar();
            Ui.reiniciarSeleccion(tabla);
            modeloTabla.setRowCount(0);
            for (UsuarioModelo u : listaActual) {
                modeloTabla.addRow(new Object[]{
                    u.getId(), u.getUsuario(), u.getNombre(), u.getRol(), u.isActivo() ? "Sí" : "No"});
            }
        } catch (SQLException ex) {
            Ui.error(this, "No se pudo cargar la lista de usuarios:\n" + ex.getMessage());
        } finally {
            cargando = false;
        }
    }

    private void mostrarSeleccion() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        UsuarioModelo u = listaActual.get(tabla.convertRowIndexToModel(fila));
        idSeleccionado = u.getId();
        txtUsuario.setText(u.getUsuario());
        txtNombre.setText(u.getNombre());
        txtContrasenia.setText("");
        cmbRol.setSelectedItem(u.getRol());
        chkActivo.setSelected(u.isActivo());
    }

    private void limpiar() {
        idSeleccionado = null;
        txtUsuario.setText("");
        txtNombre.setText("");
        txtContrasenia.setText("");
        cmbRol.setSelectedIndex(1);   // USUARIO por defecto
        chkActivo.setSelected(true);
        tabla.clearSelection();
        txtUsuario.requestFocusInWindow();
    }

    private void guardar() {
        String login = txtUsuario.getText().trim();
        String nombre = txtNombre.getText().trim();
        String clave = new String(txtContrasenia.getPassword());
        String rol = (String) cmbRol.getSelectedItem();
        boolean activo = chkActivo.isSelected();
        boolean esNuevo = (idSeleccionado == null);

        if (login.isEmpty() || nombre.isEmpty()) {
            Ui.error(this, "Llena el usuario y el nombre.");
            return;
        }
        if (login.length() > 50 || nombre.length() > 100) {
            Ui.error(this, "El usuario admite hasta 50 caracteres y el nombre hasta 100.");
            return;
        }
        if (esNuevo && clave.isEmpty()) {
            Ui.error(this, "Escribe una contraseña para el usuario nuevo.");
            return;
        }
        if (!clave.isEmpty() && clave.length() < LARGO_MINIMO_CLAVE) {
            Ui.error(this, "La contraseña debe tener al menos " + LARGO_MINIMO_CLAVE + " caracteres.");
            return;
        }

        UsuarioModelo u = new UsuarioModelo();
        u.setUsuario(login);
        u.setNombre(nombre);
        u.setRol(rol);
        u.setActivo(activo);

        try {
            if (!esNuevo && (!activo || !"ADMIN".equals(rol)) && usuarioDAO.esUltimoAdminActivo(idSeleccionado)) {
                Ui.error(this, "Este es el único administrador activo: no puedes desactivarlo ni quitarle el rol ADMIN.");
                return;
            }

            boolean ok;
            if (esNuevo) {
                ok = usuarioDAO.insertar(u, clave);
            } else {
                u.setId(idSeleccionado);
                ok = usuarioDAO.actualizar(u, clave);
            }
            if (ok) {
                Ui.info(this, esNuevo ? "Usuario registrado." : "Usuario actualizado.");
                cargarTabla();
                limpiar();
            } else {
                Ui.error(this, "No se guardó ningún cambio.");
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            Ui.error(this, "Ya existe un usuario con el nombre \"" + login + "\".");
        } catch (SQLException ex) {
            Ui.error(this, "Error de base de datos:\n" + ex.getMessage());
        }
    }

    private void eliminar() {
        if (idSeleccionado == null) {
            Ui.error(this, "Selecciona un usuario de la tabla.");
            return;
        }
        if (!Ui.confirmar(this, "¿Eliminar al usuario \"" + txtUsuario.getText() + "\"?")) {
            return;
        }
        try {
            if (usuarioDAO.esUltimoAdminActivo(idSeleccionado)) {
                Ui.error(this, "Este es el único administrador activo: no puedes eliminarlo.");
                return;
            }
            if (usuarioDAO.eliminar(idSeleccionado)) {
                Ui.info(this, "Usuario eliminado.");
                cargarTabla();
                limpiar();
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            Ui.error(this, "No se puede eliminar: el usuario tiene incidentes asociados.\n"
                    + "Desmarca \"Activo\" para impedir que ingrese al sistema.");
        } catch (SQLException ex) {
            Ui.error(this, "Error de base de datos:\n" + ex.getMessage());
        }
    }
}
