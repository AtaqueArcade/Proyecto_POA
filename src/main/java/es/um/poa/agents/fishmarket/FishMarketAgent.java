package es.um.poa.agents.fishmarket;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import org.yaml.snakeyaml.Yaml;
import jade.domain.FIPAException;
import es.um.poa.agents.POAAgent;
import es.um.poa.messages.MensajeSubscripcion;
import es.um.poa.tokens.Tokens;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.FailureException;
import jade.domain.FIPAAgentManagement.NotUnderstoodException;
import jade.domain.FIPAAgentManagement.RefuseException;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import jade.proto.AchieveREResponder;
import jade.proto.SubscriptionResponder;
import jade.proto.SubscriptionResponder.SubscriptionManager;

public class FishMarketAgent extends POAAgent {

	private static final long serialVersionUID = 1L;
	private List<AID> sellers;
	private Set<AID> buyers;

	public void setup() {
		super.setup();
		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			FishMarketAgentConfig config = initAgentFromConfigFile(configFile);

			if (config != null) {
				this.sellers = new LinkedList<AID>();
				this.buyers = new HashSet<AID>();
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
				// Registrar tanto vendedores como compradores
				MessageTemplate template = MessageTemplate.MatchConversationId(Tokens.SUBSCRIPCION);
				addBehaviour(new Protocolo_registro_respuesta(this, template));
				
				// Registrar comprardores
				MessageTemplate templateComprador = MessageTemplate.MatchConversationId("Registrar_comprador");
				addBehaviour(new Protocolo_registro_respuestaComprador(this, templateComprador));
				
				// Admite lotes de los vendedores y los disone en venta
				template = MessageTemplate.MatchConversationId(Tokens.LOTES);
				addBehaviour(new Protocolo_deposito_respuesta(this, template));
			}
		} else {
			this.getLogger().info("ERROR", "Requiere fichero de cofiguración.");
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

	private class Protocolo_registro_respuesta extends SubscriptionResponder implements SubscriptionManager {
		private static final long serialVersionUID = 1L;
		List<Subscription> subcripciones = new ArrayList<Subscription>();

		public Protocolo_registro_respuesta(Agent a, MessageTemplate mt) {
			super(a, mt);
		}

		@Override
		protected ACLMessage handleSubscription(ACLMessage subscription) {
			// Subscription s = getSubscription(subscription);
			AID sender = subscription.getSender();
			ACLMessage response = subscription.createReply();
			response.setPerformative(ACLMessage.REFUSE);
			MensajeSubscripcion ms = null;
			try {
				ms = (MensajeSubscripcion) subscription.getContentObject();
			} catch (UnreadableException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			if (!sellers.contains(sender) && ms.getRol().equals("seller")) {
				sellers.add(sender);
				response.setPerformative(ACLMessage.AGREE);
				getLogger().info("Protocolo_registro_respuesta", sender.getLocalName() + " aceptado en la lonja");
				// Incorporar al vendedor
			}
			return response;
		}

		@Override
		public boolean deregister(Subscription subscription) throws FailureException {
			synchronized (subcripciones) {
				getLogger().info("Protocolo_registro_respuesta", subscription.getMessage().getSender().getLocalName()
						+ " ha anulado su subscripcion en la lonja");
				subcripciones.remove(subscription);
				if (subcripciones.isEmpty()) {
					getLogger().info("Protocolo_registro_respuesta", "Ningun agente subscrito, eliminando.");
					getAgent().doDelete();
				}
			}
			return true;
		}

		@Override
		public boolean register(Subscription subscription) throws RefuseException, NotUnderstoodException {
			synchronized (subcripciones) {
				getLogger().info("Protocolo_registro_respuesta",
						subscription.getMessage().getSender().getLocalName() + " se ha subscrito en la lonja");
				subcripciones.add(subscription);
			}
			return true;
		}
	}

	private class Protocolo_deposito_respuesta extends CyclicBehaviour {
		private static final long serialVersionUID = 1L;
		private MessageTemplate mt;

		public Protocolo_deposito_respuesta(Agent a, MessageTemplate mt) {
			super(a);
			this.mt = mt;
		}

		@Override
		public void action() {
			ACLMessage request = myAgent.receive(mt);
			if (request != null) {// aumentar condiciones
				getLogger().info("Protocolo_deposito_respuesta", "Lotes recibidos!");
				// hacer cosas
			}
		}
	}
	
	
	private class Protocolo_registro_respuestaComprador extends AchieveREResponder {
		private static final long serialVersionUID = 1L;
		
		public Protocolo_registro_respuestaComprador(Agent a, MessageTemplate mt) {
			super(a, mt);
		}
		
		@Override
		protected ACLMessage handleRequest(ACLMessage request) throws NotUnderstoodException, RefuseException {
			String type = null;
			try {
				type = (String) request.getContentObject();
			} catch (UnreadableException e) {
				e.printStackTrace();
			}
			if(type.equals("buyers")) {
				if (!buyers.contains(request.getSender())) {
					buyers.add(request.getSender());
					ACLMessage msg = request.createReply();
					msg.setPerformative(ACLMessage.AGREE);
					return msg;
				}
				else {
					ACLMessage msg = request.createReply();
					msg.setPerformative(ACLMessage.REFUSE);
					return msg;
				}
			}
			else { //CASOS VENDEDOR
				ACLMessage msg = request.createReply();
				msg.setPerformative(ACLMessage.REFUSE);
				return msg;
			}
		}
		
	}
	
}
