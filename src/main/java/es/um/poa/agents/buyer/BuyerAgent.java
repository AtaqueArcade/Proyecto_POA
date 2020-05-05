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
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREInitiator;

public class BuyerAgent extends POAAgent {

	private AID lonjaAgent = new AID("Lonja", AID.ISLOCALNAME);
	private static final long serialVersionUID = 1L;
	private double credito;
	private List<Lot> compras;
	private Map<String, Entry<Float, Double>> objetivos;

	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			BuyerAgentConfig config = initAgentFromConfigFile(configFile);
			if (config != null) {

				objetivos = new HashMap<String, Entry<Float, Double>>();
				objetivos.put("sardina", new SimpleEntry<Float, Double>((float) 10.00, 5.0));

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

	private class Protocolo_registro_comprador extends AchieveREInitiator {
		private static final long serialVersionUID = 1L;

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

	private class Protocolo_apertura_credito extends OneShotBehaviour {

		private static final long serialVersionUID = 1L;
		private ACLMessage request;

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

	private class Protocolo_retirada_compras extends TickerBehaviour {

		private static final long serialVersionUID = 1L;
		private ACLMessage request;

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
					getLogger().info("Protocolo_retirada_compras", "La lonja ha denegado al Agente comprador "
							+ getAgent().getName() + " retirar sus compras");
				}
			}
		}
	}

	private class Protocolo_subasta_respuesta extends CyclicBehaviour {

		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;
		private ACLMessage msg;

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
					getLogger().info("Protocolo_subasta_respuesta", "La lonja ha denegado al Agente comprador "
							+ getAgent().getName() + " pujar por un lote deseado");
				}
			}

		}

	}
}
