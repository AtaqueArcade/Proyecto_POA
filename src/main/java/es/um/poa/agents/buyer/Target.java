package es.um.poa.agents.buyer;

/**
 * Clase que representa los Targets/Objetivos que tiene un comprador a la hora
 * de pujar en una subasta
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class Target {

	// -------------
	// Atributos
	// -------------

	/**
	 * Nombre del pescado que el comprador esta interesado en comprar
	 */
	private String fish;

	/**
	 * Cantidad de kilos que dicho pescado debe pesar para que sea interesante pujar
	 * por el
	 */
	private float kilos;

	/**
	 * Precio que esta dispuesto el comprador a pagar como maximo por ese tipo de
	 * mercancia
	 */
	private double precio;

	/**
	 * @return Peso que debe tener la mercancia para entrar a formar parte de
	 *         nuestros objetivos en la subasta
	 */
	public float getKilos() {
		return kilos;
	}

	/**
	 * @param kilos Los kilos que queremos fijar como objetivo
	 */
	public void setKilos(float kilos) {
		this.kilos = kilos;
	}

	/**
	 * @return Precio que debe de tener la mercancia para entrar a formar parte de
	 *         nuestros objetivos en la subasta
	 */
	public double getPrecio() {
		return precio;
	}

	/**
	 * @param precio El precio que queremos fijar como objetivo
	 */
	public void setPrecio(double precio) {
		this.precio = precio;
	}

	/**
	 * @return El nombre del pez por el que el agente comprador quiere pujar
	 */
	public String getFish() {
		return fish;
	}

	/**
	 * @param fish El nombre del pez que queremos establecer como objetivo
	 */
	public void setFish(String fish) {
		this.fish = fish;
	}
}