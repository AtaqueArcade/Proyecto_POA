package es.um.poa.agents.seller;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedList;
import java.util.List;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREInitiator;
import org.yaml.snakeyaml.Yaml;
import es.um.poa.agents.POAAgent;
import es.um.poa.messages.MensajeLotes;
import es.um.poa.messages.MensajePago;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.tokens.Tokens;

/**
 * Clase que representa un agente Vendedor
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class SellerAgent extends POAAgent {

	// -------------
	// Atributos
	// -------------

	/**
	 * AID de la Lonja, lo usaremos como receptor de muchos de los mensajes que
	 * se envían
	 */
	private AID lonjaAgent;

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * Lotes que tiene a disposicion el agente vendedor
	 */
	private List<Lot> lotes;

	/**
	 * Lotes que el vendedor tendría para reponer
	 */
	private List<Lot> capturas;

	/**
	 * Cantidad de dinero que el agente vendedor recibe como beneficio tras la
	 * venta de sus lotes
	 */
	private double beneficios;

	/**
	 * Decision que toma el agente vendedor, si es true acepta los pagos que la
	 * lonja le notifique en cuanto tenga algun beneficio. En caso de ser false
	 * el agente vendedor sera el que notifique a la lonja cuando quiere cobrar
	 */
	private boolean aceptarPagos;

	/**
	 * Variable booleana para comprobar si la lonja a avisado ya al vendedor de
	 * que puede retirar sus beneficios
	 */
	private boolean lonjaConfirmaPago;

	/**
	 * Numero de veces que el vendedor reabastece su mercancia
	 */
	private int controlReabastecer;

	/**
	 * Variable de control que usamos para saber si ya hemos reabastecido la
	 * mercancia del agente vendedor el numero de veces establecido
	 */
	private int contadorReabastecer;

	/**
	 * En esta funcion se inicializa el agente y se añaden todos sus
	 * comportamientos
	 */
	public void setup() {
		super.setup();

		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			SellerAgentConfig config = initAgentFromConfigFile(configFile);
			if (config != null) {
				// Buscar la lonja en el DFA
				DFAgentDescription tm = new DFAgentDescription();
				ServiceDescription sd = new ServiceDescription();
				sd.setType("Lonja");
				tm.addServices(sd);
				DFAgentDescription[] result;
				try {
					this.getLogger().info("INFO", this.getName() + " buscando la lonja");
					do {
						Thread.sleep(1000);
						result = DFService.search(this, tm);
					} while (result.length <= 0);
					lonjaAgent = result[0].getName();
					this.getLogger().info("INFO", this.getName() + " encontro la Lonja");
				} catch (FIPAException fe) {
					fe.printStackTrace();
				} catch (InterruptedException e) {
					e.printStackTrace();
				}

				this.lotes = config.getLots();
				this.capturas = config.getCapturas();
				this.beneficios = 0;
				this.aceptarPagos = config.isDecision();
				this.lonjaConfirmaPago = false;
				this.controlReabastecer = config.getControlReabastecer();
				this.contadorReabastecer = config.getContadorReabastecer();

				// Registrar en la lonja
				ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.REGISTRO);
				MensajeRegistro mr = new MensajeRegistro();
				mr.setRol("seller");
				try {
					request.setContentObject(mr);
				} catch (IOException e) {
					e.printStackTrace();
				}
				addBehaviour(new Protocolo_registro_vendedor(this, request));

				// Vuelve a conseguir pescado periódicamente
				addBehaviour(new Protocolo_reabastecer(this, config.getFrecuenciaReabastecer()));

				// Depositar las mercancías en la lonja periódicamente
				addBehaviour(new Protocolo_deposito(this, config.getFrecuenciaDeposito()));

				// Responder a las proposiciones de la lonja de retirar el
				// dinero
				MessageTemplate template = MessageTemplate.MatchConversationId(Tokens.INGRESO);
				addBehaviour(new Protocolo_cobro_respuesta(template));

				// Si es un agente de los que retira el dinero voluntariamente,
				// Lo pedirá con la cadencia que considere
				if (!aceptarPagos) {
					addBehaviour(new Protocolo_cobro_propio(this, 12000));
				}

				// Recibir a los lotes no comprados y actuar en consecuencia
				template = MessageTemplate.MatchConversationId(Tokens.SUBASTA);
				addBehaviour(new Protocolo_subasta_respuesta(template));
			} else {
				doDelete();
			}
		} else {
			getLogger().info("ERROR", "Requiere fichero de cofiguracion.");
			doDelete();
		}
	}

	/**
	 * @param fileName
	 *            Archivo que contiene la configuración del agente
	 * @return Configuracion tras ser parseada
	 */
	private SellerAgentConfig initAgentFromConfigFile(String fileName) {
		SellerAgentConfig config = null;
		try {
			Yaml yaml = new Yaml();
			InputStream inputStream;
			inputStream = new FileInputStream(fileName);
			config = yaml.load(inputStream);
			getLogger().info("initAgentFromConfigFile", config.toString());
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}
		return config;
	}

	/**
	 * Clase que controla el comportamiento del agente vendedor a la hora de
	 * registrarse en la lonja
	 */
	private class Protocolo_registro_vendedor extends AchieveREInitiator {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * @param a
		 *            Agente que manda el mensaje
		 * @param msg
		 *            Mensaje de registro mandado por el agente
		 */
		public Protocolo_registro_vendedor(Agent a, ACLMessage msg) {
			super(a, msg);
		}

		@Override
		protected void handleAgree(ACLMessage agree) {
			getLogger().info("Protocolo_registro_vendedor", "Agente vendedor" + getAgent().getName() + " registrado");
		}

		@Override
		protected void handleRefuse(ACLMessage refuse) {
			getLogger().info("Protocolo_registro_comprador",
					"Agente vendedor " + getAgent().getName() + " no registrado");
		}
	}

	/**
	 * Clase que controla el comportamiento del agente vendedor a la hora de
	 * reabastecer sus productos
	 */
	private class Protocolo_reabastecer extends TickerBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * @param a
		 *            Agente vendedor
		 * @param period
		 *            Frecuencia con la que sera ejecutado este comportamiento
		 *            continuamente
		 */
		public Protocolo_reabastecer(Agent a, long period) {
			super(a, period);
		}

		@Override
		protected void onTick() {
			if (contadorReabastecer < controlReabastecer) {
				synchronized (lotes) {
					// El vendedor ha recargado sus lotes
					lotes.addAll(capturas);
					contadorReabastecer++;
				}
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente vendedor a la hora de
	 * reabastecer sus productos
	 */
	private class Protocolo_deposito extends TickerBehaviour {
		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Mensaje que sera enviado
		 */
		private ACLMessage request;

		/**
		 * Lista que contiene los lotes que el vendedor le da a la lonja para
		 * que esta los venda
		 */
		private LinkedList<Lot> lotesAVender;

		/**
		 * @param a
		 *            Agente vendedor
		 * @param period
		 *            Frecuencia con la que sera ejecutado este comportamiento
		 *            continuamente
		 */
		public Protocolo_deposito(Agent a, long period) {
			super(a, period);
		}

		@Override
		public void onTick() {
			if (lotes.size() > 0) {
				lotesAVender = new LinkedList<Lot>();
				synchronized (lotes) {
					lotesAVender.addAll(lotes);
					lotes.removeAll(lotesAVender);
				}
				request = new ACLMessage(ACLMessage.REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.LOTES);
				MensajeLotes ml = new MensajeLotes();
				ml.setLotes(lotesAVender);
				try {
					request.setContentObject(ml);
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				myAgent.send(request);
				MessageTemplate mt = MessageTemplate.MatchConversationId(Tokens.LOTES);
				ACLMessage response = myAgent.receive(mt);
				if (response != null) {
					if (response.getPerformative() == ACLMessage.AGREE) {
						// El vendedor ha vaciado sus lotes
						// Actuar en consecuencia
					} else if (response.getPerformative() == ACLMessage.REFUSE) {
						getLogger().info("Protocolo_deposito",
								"El vendedor " + getAgent().getName() + " ha sido rechazado por la lonja");
					}
				}
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente vendedor a la hora de
	 * cobrar por los lotes vendidos en la subasta
	 */
	private class Protocolo_cobro_respuesta extends CyclicBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Plantilla que formara el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param mt
		 *            Plantilla que sera usada para formar el mensaje que
		 *            posteriormente se envia
		 */
		public Protocolo_cobro_respuesta(MessageTemplate mt) {
			super();
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage response = myAgent.receive(mt);
			if (response != null) {
				if (response.getPerformative() == ACLMessage.INFORM) {
					if (aceptarPagos) {
						msg = new ACLMessage(ACLMessage.AGREE);
						msg.setConversationId(Tokens.INGRESO);
						msg.addReceiver(lonjaAgent);
						myAgent.send(msg);
					} else {
						msg = new ACLMessage(ACLMessage.REFUSE);
						msg.setConversationId(Tokens.INGRESO);
						msg.addReceiver(lonjaAgent);
						myAgent.send(msg);
						lonjaConfirmaPago = true;
					}
				} else if (response.getPerformative() == ACLMessage.CONFIRM) {
					try {
						MensajePago mp = (MensajePago) response.getContentObject();
						beneficios += mp.getCantidad();
						getLogger().info("Protocolo_cobro_respuesta", "Agente " + getAgent().getName() + " ha obtenido "
								+ mp.getCantidad() + " [Beneficio total: " + beneficios + " ]");
					} catch (UnreadableException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				} else if (response.getPerformative() == ACLMessage.FAILURE) {
					getLogger().info("Protocolo_cobro_respuesta",
							"Agente " + getAgent().getName() + " no ha podido obtener sus beneficios");
				}
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente vendedor a la hora de
	 * cobrar por los lotes vendidos en la subasta. En este caso es el vendedor
	 * el que inicia la conversacion en el momento que quiere cobrar
	 */
	private class Protocolo_cobro_propio extends TickerBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param a
		 *            Agente vendedor
		 * @param period
		 *            Frecuencia con la que sera ejecutado este comportamiento
		 *            continuamente
		 */
		public Protocolo_cobro_propio(Agent a, long period) {
			super(a, period);
		}

		@Override
		protected void onTick() {
			// Solo se activa si ya ha recibido una petición de la lonja como
			// que hay pagos.
			if (lonjaConfirmaPago) {
				msg = new ACLMessage(ACLMessage.AGREE);
				msg.setConversationId(Tokens.INGRESO);
				msg.addReceiver(lonjaAgent);
				myAgent.send(msg);
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente vendedor a la hora de no
	 * haber conseguido vende uno de los lotes entregados a la lonja
	 */
	private class Protocolo_subasta_respuesta extends CyclicBehaviour {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * Plantilla que formara el mensaje a enviar
		 */
		private MessageTemplate mt;

		/**
		 * Mensaje a enviar
		 */
		private ACLMessage msg;

		/**
		 * @param mt
		 *            Plantilla que sera usada para formar el mensaje que
		 *            posteriormente se envia
		 */
		public Protocolo_subasta_respuesta(MessageTemplate mt) {
			super();
			this.mt = mt;
		}

		@Override
		public void action() {
			msg = myAgent.receive(mt);
			if (msg != null)
				getLogger().info("Protocolo_subasta_respuesta",
						"Agente vendedor" + getAgent().getName() + " notificado de su lote sin vender");
		}
	}
}