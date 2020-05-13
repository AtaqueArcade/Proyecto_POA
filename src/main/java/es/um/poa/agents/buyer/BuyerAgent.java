package es.um.poa.agents.buyer;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.AbstractMap.SimpleEntry;
import org.yaml.snakeyaml.Yaml;
import es.um.poa.agents.POAAgent;
import es.um.poa.agents.seller.Lot;
import es.um.poa.messages.MensajeCompra;
import es.um.poa.messages.MensajeCredito;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.messages.MensajeSubasta;
import es.um.poa.tokens.Tokens;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREInitiator;

/**
 * Clase que representa un agente Comprador
 * 
 * @author Daniel Ibañez Molero y Juan Jose Lopez Martinez
 */
public class BuyerAgent extends POAAgent {

	// -------------
	// Atributos
	// -------------

	/**
	 * AID de la Lonja, lo usaremos como receptor de muchos de los mensajes que se
	 * envían
	 */
	private AID lonjaAgent;

	/**
	 * La clase es serializable, por tanto debe tener un serialVersionUID
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * Cantidad de dinero de la que dispone el comprador
	 */
	private double credito;

	/**
	 * Compras representa una lista con los lotes que el comprador ha obtenido en la
	 * subasta
	 */
	private List<Lot> compras;

	/**
	 * Objetivos es el mapa que tiene cada comprador para representar las distintas
	 * mercancias por las que van a pujar en caso de que salgan a subasta
	 */
	private Map<String, Entry<Float, Double>> objetivos; // Pescao, peso, precio

	/**
	 * En esta funcion se inicializa el agente y se añaden todos sus comportamientos
	 */
	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			BuyerAgentConfig config = initAgentFromConfigFile(configFile);
			objetivos = new HashMap<String, Entry<Float, Double>>();
			if (config != null) {
				//Buscar la lonja en el DFA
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
					}while (result.length <= 0);
					lonjaAgent = result[0].getName();
					this.getLogger().info("INFO", this.getName() + " encontro la Lonja");
				} catch (FIPAException fe) {
					fe.printStackTrace();
				} catch (InterruptedException e) {
					e.printStackTrace();
				}

				for (Target t : config.getObjetivos()) {
					objetivos.put(t.getFish(), new SimpleEntry<Float, Double>((float) t.getKilos(), t.getPrecio()));
				}

				this.credito = config.getBudget();
				compras = new LinkedList<Lot>();

				// Registrar en la lonja
				ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.REGISTRO);
				MensajeRegistro mr = new MensajeRegistro();
				mr.setRol("buyer");
				try {
					request.setContentObject(mr);
				} catch (IOException e) {
					e.printStackTrace();
				}
				addBehaviour(new Protocolo_registro_comprador(this, request));

				// Retirar los lotes comprados
				request = new ACLMessage(ACLMessage.REQUEST);
				request.addReceiver(lonjaAgent);
				request.setConversationId(Tokens.COMPRAS);
				addBehaviour(new Protocolo_retirada_compras(this, 20000, request));

				// Atender a la lonja
				MessageTemplate template = MessageTemplate.MatchConversationId(Tokens.SUBASTA);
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
	 * @param fileName Archivo que contiene la configuración del agente
	 * @return Configuracion tras ser parseada
	 */
	private BuyerAgentConfig initAgentFromConfigFile(String fileName) {
		BuyerAgentConfig config = null;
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
	 * Clase que controla el comportamiento del agente comprador a la hora de
	 * registrarse en la lonja
	 */
	private class Protocolo_registro_comprador extends AchieveREInitiator {

		// -------------
		// Atributos
		// -------------

		/**
		 * La clase es serializable, por tanto debe tener un serialVersionUID
		 */
		private static final long serialVersionUID = 1L;

		/**
		 * @param a   Agente que manda el mensaje
		 * @param msg Mensaje de registro mandado por el agente
		 */
		public Protocolo_registro_comprador(Agent a, ACLMessage msg) {
			super(a, msg);
		}

		@Override
		protected void handleAgree(ACLMessage agree) {
			getLogger().info("Protocolo_registro_comprador",
					"Agente comprador " + getAgent().getName() + " registrado");

			// Añadir todo el crédito a la cuenta del comprador
			ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
			request.addReceiver(lonjaAgent);
			request.setConversationId(Tokens.CREDITO);
			MensajeCredito mc = new MensajeCredito();
			mc.setCredito(credito);
			try {
				request.setContentObject(mc);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			myAgent.addBehaviour(new Protocolo_apertura_credito(request));

		}

		@Override
		protected void handleRefuse(ACLMessage refuse) {
			getLogger().info("Protocolo_registro_comprador",
					"Agente comprador " + getAgent().getName() + " no registrado");
		}
	}

	/**
	 * Clase que controla el comportamiento del agente comprador a la hora de abrir
	 * una linea de credito en la lonja
	 */
	private class Protocolo_apertura_credito extends OneShotBehaviour {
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
		 * @param request Mensaje que contiene la informacion necesaria para enviar la
		 *                cantidad de credito que tiene el agente comprador
		 */
		public Protocolo_apertura_credito(ACLMessage request) {
			super();
			this.request = request;
		}

		@Override
		public void action() {
			try {
				if (((MensajeCredito) request.getContentObject()).getCredito() > 0) {
					myAgent.send(request);
				} else
					getLogger().info("Protocolo_apertura_credito",
							"Agente comprador " + getAgent().getName() + " no registrado");
			} catch (UnreadableException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente comprador a la hora de querer
	 * retirar las compras obtenidas tras una subasta
	 */
	private class Protocolo_retirada_compras extends TickerBehaviour {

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
		 * @param a       Agente comprador
		 * @param period  Frecuencia con la que sera ejecutado este comportamiento
		 *                continuamente
		 * @param request Mensaje que contiene la informacion necesaria para procesar la
		 *                retirada de las compras que ha obtenido el agente comprador
		 */
		public Protocolo_retirada_compras(Agent a, long period, ACLMessage request) {
			super(a, period);
			this.request = request;
		}

		@Override
		protected void onTick() {
			myAgent.send(request);
			ACLMessage response = myAgent.receive();
			if (response != null) {
				if (response.getPerformative() == ACLMessage.AGREE) {
					try {
						MensajeCompra mc = (MensajeCompra) response.getContentObject();
						compras.addAll(mc.getLotes());
						credito = mc.getCreditoRestante();
						getLogger().info("Protocolo_retirada_compras", "El agente comprador " + getAgent().getName()
								+ " ha recogido los lotes " + mc.getLotes().toString() + "de su cuenta");
					} catch (UnreadableException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}

				} else if (response.getPerformative() == ACLMessage.REFUSE) {
					// O no se ha llegado a registrar el agente o no tiene
					// dinero que sacar. Actuar en consecuencia
				}
			}
		}
	}

	/**
	 * Clase que controla el comportamiento del agente comprador a la hora de querer
	 * pujar por un lote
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
		 * @param mt Plantilla que sera usada para formar el mensaje que posteriormente se envia
		 */
		public Protocolo_subasta_respuesta(MessageTemplate mt) {
			this.mt = mt;
		}

		@Override
		public void action() {
			msg = myAgent.receive(mt);
			if (msg != null) {
				if (msg.getPerformative() == ACLMessage.INFORM) {
					try {
						MensajeSubasta ms = (MensajeSubasta) msg.getContentObject();
						double precioOfertado = ms.getPrecio();
						Lot loteOfertado = ms.getLote();
						// Si la oferta se es deseable se compra
						if (objetivos.containsKey(loteOfertado.getType())) {
							Entry<Float, Double> datos = objetivos.get(loteOfertado.getType());
							if ((loteOfertado.getKg() >= datos.getKey()) && (precioOfertado <= datos.getValue())) {
								ACLMessage response = msg.createReply();
								response.setConversationId(Tokens.SUBASTA);
								myAgent.send(response);
							}
						}
					} catch (UnreadableException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				} else if (msg.getPerformative() == ACLMessage.REFUSE) {
					// Otro agente se ha adelantado a este comprador,
					// actuar en consecuencia
				}
			}
		}
	}
}
