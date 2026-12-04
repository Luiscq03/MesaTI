package modelo;

import java.sql.Timestamp;

public class IncidenteModelo {

    /** Valores que usa el combo de "Registrar incidente" y los filtros del reporte. */
    public static final String[] CATEGORIAS = {"Hardware", "Software", "Red", "Otro"};

    /** Los mismos estados que muestra el Menú: abiertos, en atención, escalados y resueltos. */
    public static final String[] ESTADOS = {"Abierto", "En atención", "Escalado", "Resuelto"};

    private int id;
    private String titulo;
    private String categoria;
    private String descripcion;
    private String estado = "Abierto";
    private Timestamp fechaRegistro;
    private Integer idUsuario;   // puede ser null
    private Integer idTecnico;   // puede ser null

    public IncidenteModelo() {
    }

    public IncidenteModelo(String titulo, String categoria, String descripcion) {
        this.titulo = titulo;
        this.categoria = categoria;
        this.descripcion = descripcion;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public Timestamp getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(Timestamp fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }

    public Integer getIdTecnico() { return idTecnico; }
    public void setIdTecnico(Integer idTecnico) { this.idTecnico = idTecnico; }

    /** Texto con el formato que ya usaba la pantalla "Ver incidentes". */
    @Override
    public String toString() {
        return "#" + id + "  [" + estado + "]  " + (fechaRegistro != null ? fechaRegistro : "") + "\n"
                + "Título: " + titulo + "\n"
                + "Categoría: " + categoria + "\n"
                + "Descripción: " + descripcion;
    }
}
