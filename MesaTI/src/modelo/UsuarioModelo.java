package modelo;

public class UsuarioModelo {

    private int id;
    private String usuario;
    private String nombre;
    private String rol;
    private boolean activo = true;

    public UsuarioModelo() {
    }

    public UsuarioModelo(int id, String usuario, String nombre, String rol) {
        this(id, usuario, nombre, rol, true);
    }

    public UsuarioModelo(int id, String usuario, String nombre, String rol, boolean activo) {
        this.id = id;
        this.usuario = usuario;
        this.nombre = nombre;
        this.rol = rol;
        this.activo = activo;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
