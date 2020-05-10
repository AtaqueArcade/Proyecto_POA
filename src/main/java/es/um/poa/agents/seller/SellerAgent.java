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

public class SellerAgent extends POAAgent {
	private AID lonjaAgent = new AID("Lonja", AID.ISLOCALNAME);
	private static final long serialVersionUID = 1L;
	private List<Lot> lotes;
	private List<Lot> capturas;
	private double beneficios;
	private boolean aceptarPagos;
	private boolean lonjaConfirmaPago;
	private int controlReabastecer;
	private int contadorReabastecer;
	

	public void setup() {
		super.setup();

		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			SellerAgentConfig config = initAgentFromConfigFile(configFile);
			if (config != null) {
				this.lotes = new LinkedList<Lot>();
				this.capturas = config.getLots();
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

	private class Protocolo_registro_vendedor extends AchieveREInitiator {
		private static final long serialVersionUID = 1L;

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

	private class Protocolo_reabastecer extends TickerBehaviour {
		private static final long serialVersionUID = 1L;

		public Protocolo_reabastecer(Agent a, long period) {
			super(a, period);
		}

		@Override
		protected void onTick() {
			if(contadorReabastecer < controlReabastecer) {
				// El vendedor a recargado sus lotes
				lotes.addAll(capturas);
				contadorReabastecer++;				
			}			
		}
	}

	private class Protocolo_deposito extends TickerBehaviour {
		private ACLMessage request;
		private LinkedList<Lot> lotesAVender;

		public Protocolo_deposito(Agent a, long period) {
			super(a, period);
		}

		private static final long serialVersionUID = 1L;

		public void onTick() {
			if (lotes.size() > 0) {
				lotesAVender = new LinkedList<Lot>();
				lotesAVender.addAll(lotes);
				lotes.removeAll(lotesAVender);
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

	private class Protocolo_cobro_respuesta extends CyclicBehaviour {
		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;
		private ACLMessage msg;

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

	private class Protocolo_cobro_propio extends TickerBehaviour {
		private static final long serialVersionUID = 1L;
		private ACLMessage msg;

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

	private class Protocolo_subasta_respuesta extends CyclicBehaviour {
		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;
		private ACLMessage msg;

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