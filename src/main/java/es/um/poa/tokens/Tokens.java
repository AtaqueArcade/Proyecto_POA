package es.um.poa.tokens;

/**
 * Clase que representa los distintos ConversationID que usaremos en el
 * intercambio de mensajes en la practica
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class Tokens {

	// -------------
	// Atributos
	// -------------

	/**
	 * ConversationID para los mensajes de registro tanto de compradores como de
	 * vendedores
	 */
	public static final String REGISTRO = "registro";

	/**
	 * ConversationID para los mensajes de deposito de lotes en la lonja
	 */
	public static final String LOTES = "lotes";

	/**
	 * ConversationID para los mensajes de que involucran pagos por parte de la
	 * lonja
	 */
	public static final String INGRESO = "ingreso";

	/**
	 * ConversationID para los mensajes de apertura de lineas de credito
	 */
	public static final String CREDITO = "credito";

	/**
	 * ConversationID para los mensajes de retirada de compras por parte de los
	 * agentes compradores
	 */
	public static final String COMPRAS = "compras";

	/**
	 * ConversationID para los mensajes que se involucran en la subasta
	 */
	public static final String SUBASTA = "subasta";
}