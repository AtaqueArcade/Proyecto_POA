package es.um.poa.agents.fishmarket;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.Yaml;
import jade.domain.FIPAException;
import es.um.poa.agents.POAAgent;
import es.um.poa.agents.seller.Lot;
import es.um.poa.messages.MensajeCompra;
import es.um.poa.messages.MensajeCredito;
import es.um.poa.messages.MensajeLotes;
import es.um.poa.messages.MensajePago;
import es.um.poa.messages.MensajeRegistro;
import es.um.poa.tokens.Tokens;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.NotUnderstoodException;
import jade.domain.FIPAAgentManagement.RefuseException;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREResponder;

public class FishMarketAgent extends POAAgent {

	private static final long serialVersionUID = 1L;
	private Set<AID> sellers;
	private Set<AID> buyers;
	private Map<AID, List<Lot>> lotes;
	private Map<AID, List<Lot>> lotesComprados;
	private Map<AID, Double> ingresosSeller;
	private Map<AID, Double> creditoBuyer;

	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			FishMarketAgentConfig config = initAgentFromConfigFile(configFile);

			if (config != null) {
				this.sellers = new HashSet<AID>();
				this.buyers = new HashSet<AID>();
				this.lotes = new HashMap<AID, List<Lot>>();
				this.lotesComprados = new HashMap<AID, List<Lot>>();
				this.ingresosSeller = new HashMap<AID, Double>();
				this.creditoBuyer = new HashMap<AID, Double>();
				DFAgentDescription dfd = new DFAgentDescription();
				dfd.setName(getAID());
				ServiceDescription sd = new ServiceDescription();
				sd.setName("Lonja");
				sd.setType("Lonja");
				dfd.addServices(sd);
				try {
					DFService.register(this, dfd);
				} catch (FIPAException fe) {
					fe.printStackTrace();
				}

				// Registrar agentes en la lonja
				MessageTemplate template = MessageTemplate.MatchConversationId(Tokens.REGISTRO);
				addBehaviour(new Protocolo_registro_respuesta(this, template));

				// Admitir lotes de los vendedores
				template = MessageTemplate.MatchConversationId(Tokens.LOTES);
				addBehaviour(new Protocolo_deposito_respuesta(this, template));

				// Ingresar dinero de los vendedores
				template = MessageTemplate.MatchConversationId(Tokens.INGRESO);
				addBehaviour(new Protocolo_cobro(this, 6000, template));

				// Ingresar dinero en las cuentas de los compradores
				template = MessageTemplate.MatchConversationId(Tokens.CREDITO);
				addBehaviour(new Protocolo_apertura_credito_respuesta(template));

				// Procesar las compras de los compradores
				template = MessageTemplate.MatchConversationId(Tokens.COMPRAS);
				addBehaviour(new Protocolo_retirada_compras_respuesta(template));

			}
		} else {
			this.getLogger().info("ERROR", "Requiere fichero de cofiguraci√≥n.");
			doDelete();
		}
	}

	private FishMarketAgentConfig initAgentFromConfigFile(String fileName) {
		FishMarketAgentConfig config = null;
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

	private class Protocolo_registro_respuesta extends AchieveREResponder {
		private static final long serialVersionUID = 1L;
		MensajeRegistro mr;

		public Protocolo_registro_respuesta(Agent a, MessageTemplate mt) {
			super(a, mt);
		}

		@Override
		protected ACLMessage handleRequest(ACLMessage request) throws NotUnderstoodException, RefuseException {
			try {
				mr = (MensajeRegistro) request.getContentObject();
			} catch (UnreadableException e) {
				e.printStackTrace();
			}
			ACLMessage msg = request.createReply();
			// Caso comprador
			if (mr.getRol().equals("buyer") && !buyers.contains(request.getSender())) {
				buyers.add(request.getSender());
				msg.setPerformative(ACLMessage.AGREE);
				return msg;
			}
			// Caso vendedor
			else if (mr.getRol().equals("seller") && !sellers.contains(request.getSender())) {
				sellers.add(request.getSender());
				msg.setPerformative(ACLMessage.AGREE);
				return msg;
			}
			// Registro no v·lido
			else {
				msg.setPerformative(ACLMessage.REFUSE);
				return msg;
			}
		}

		@Override
		protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
			return response;
		}
	}

	private class Protocolo_deposito_respuesta extends CyclicBehaviour {
		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;
		private ACLMessage msg;

		public Protocolo_deposito_respuesta(Agent a, MessageTemplate mt) {
			super(a);
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage request = myAgent.receive(mt);
			if (request != null && request.getPerformative() == ACLMessage.REQUEST) {
				msg = request.createReply();
				msg.setPerformative(ACLMessage.REFUSE);
				if (sellers.contains(request.getSender())) {
					MensajeLotes ml = null;
					try {
						ml = (MensajeLotes) request.getContentObject();
					} catch (UnreadableException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					ml.getLotes();
					synchronized (lotes) {
						if (lotes.get(request.getSender()) == null) {
							lotes.put(request.getSender(), new LinkedList<Lot>());
						}
						lotes.get(request.getSender()).addAll(ml.getLotes());
					}
					msg.setPerformative(ACLMessage.AGREE);
				}
				myAgent.send(msg);
			}
		}
	}

	private class Protocolo_cobro extends TickerBehaviour {
		private static final long serialVersionUID = 1L;
		private Set<AID> sellers_to_avoid = new HashSet<AID>();
		private MessageTemplate mt;
		private ACLMessage msg;

		public Protocolo_cobro(Agent a, long period, MessageTemplate mt) {
			super(a, period);
			this.mt = mt;
		}

		public void onTick() {
			msg = new ACLMessage(ACLMessage.INFORM);
			for (AID seller : sellers) {
				if ((ingresosSeller.get(seller) != null) && (ingresosSeller.get(seller) > 0)
						&& !sellers_to_avoid.contains(seller)) {
					msg = new ACLMessage(ACLMessage.INFORM);
					msg.addReceiver(seller);
					msg.setConversationId(Tokens.INGRESO);
					myAgent.send(msg);
				}
			}
			// Dos formas de procesar el pago: que confirme la transacciÛn en el
			// momento o que el vendedor la deniegue para requerirla
			// Èl con sus par·metros
			ACLMessage request = myAgent.receive(mt);
			if (request != null) {
				// Deniega el pago, enviar· el mensaje cuando considere
				if (request.getPerformative() == ACLMessage.REFUSE)
					sellers_to_avoid.add(request.getSender());
				// Acepta todos los pagos, automatizados y del vendedor
				else if (request.getPerformative() == ACLMessage.AGREE) {
					if ((ingresosSeller.get(request.getSender()) != null)
							&& (ingresosSeller.get(request.getSender()) > 0)) {
						ACLMessage payment = new ACLMessage(ACLMessage.REQUEST);
						payment.addReceiver(request.getSender());
						payment.setConversationId(Tokens.INGRESO);
						MensajePago mp = new MensajePago();
						mp.setCantidad(ingresosSeller.get(request.getSender()));
						try {
							payment.setContentObject(mp);
						} catch (IOException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
						myAgent.send(payment);
						synchronized (ingresosSeller) {
							ingresosSeller.put(request.getSender(), 0.0);
						}
					} else {
						ACLMessage wrongPayment = new ACLMessage(ACLMessage.FAILURE);
						wrongPayment.addReceiver(request.getSender());
						wrongPayment.setConversationId(Tokens.INGRESO);
						myAgent.send(wrongPayment);
					}
				}
			}
		}
	}

	private class Protocolo_apertura_credito_respuesta extends CyclicBehaviour {
		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;
		private ACLMessage msg;

		public Protocolo_apertura_credito_respuesta(MessageTemplate mt) {
			this.mt = mt;
		}

		@Override
		public void action() {
			msg = myAgent.receive(mt);
			if (msg != null) {
				if ((msg.getPerformative() == ACLMessage.REQUEST) && buyers.contains(msg.getSender())) {
					try {
						MensajeCredito mc = (MensajeCredito) msg.getContentObject();
						creditoBuyer.put(msg.getSender(), mc.getCredito());
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
			}
		}
	}

	private class Protocolo_retirada_compras_respuesta extends CyclicBehaviour {

		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;
		private ACLMessage msg;

		public Protocolo_retirada_compras_respuesta(MessageTemplate mt) {
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage request = myAgent.receive(mt);
			if (request != null) {
				msg = request.createReply();
				msg.setPerformative(ACLMessage.REFUSE);
				if ((request.getPerformative() == ACLMessage.REQUEST) && (buyers.contains(request.getSender()))
						&& lotesComprados.containsKey(request.getSender())
						&& (lotesComprados.get(request.getSender()).size() > 0)) {
					msg.setPerformative(ACLMessage.AGREE);
					MensajeCompra mc = new MensajeCompra();
					mc.setLotes(lotesComprados.get(request.getSender()));
					lotesComprados.put(request.getSender(), new LinkedList<Lot>());
					try {
						msg.setContentObject(mc);
					} catch (IOException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
				myAgent.send(msg);
			}
		}

	}
}
