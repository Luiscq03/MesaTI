package modelo;

public class TecnicoModelo {

    private int id;
    private String nombre;
    private String especialidad;
    private boolean activo = true;

    public TecnicoModelo() {
    }

    public TecnicoModelo(int id, String nombre, String especialidad, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.especialidad = especialidad;
        this.activo = activo;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    /** Es lo que se ve dentro de los combos. */
    @Override
    public String toString() {
        return activo ? nombre : nombre + " (inactivo)";
    }
}
