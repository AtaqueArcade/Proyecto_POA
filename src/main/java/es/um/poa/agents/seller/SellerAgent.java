package es.um.poa.agents.seller;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Vector;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.SimpleBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPANames;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.proto.SubscriptionInitiator;
import org.yaml.snakeyaml.Yaml;
import es.um.poa.agents.POAAgent;
import es.um.poa.messages.MensajeLotes;
import es.um.poa.messages.MensajeSubscripcion;
import es.um.poa.tokens.Tokens;

public class SellerAgent extends POAAgent {
	private AID lonja;
	private static final long serialVersionUID = 1L;
	private List<Lot> lotes;

	public void setup() {
		super.setup();

		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			SellerAgentConfig config = initAgentFromConfigFile(configFile);
			if (config != null) {
				this.lotes = config.getLots();
				// Busca una lonja en el directorio
				addBehaviour(new Protocolo_encuentra_lonja());
				// Registro en la lonja
				ACLMessage msg = new ACLMessage(ACLMessage.SUBSCRIBE);
				msg.setConversationId("Registrar_vendedor");
				msg.setPerformative(ACLMessage.SUBSCRIBE);
				msg.addReceiver(lonja);
				addBehaviour(new Protocolo_registro_vendedor(this, msg));
				// Añade mercancía periodicamente
				addBehaviour(new Protocolo_deposito(this, 6000));
			} else {
				doDelete();
			}
		} else {
			getLogger().info("ERROR", "Requiere fichero de cofiguraciÃ³n.");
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

	private class Protocolo_encuentra_lonja extends SimpleBehaviour {
		private static final long serialVersionUID = 1L;
		private boolean fin = false;

		public void action() {
			DFAgentDescription template = new DFAgentDescription();
			ServiceDescription sd = new ServiceDescription();
			sd.setType("Lonja");
			template.addServices(sd);
			try {
				DFAgentDescription[] result = DFService.search(myAgent, template);
				if (result.length == 1) {
					lonja = result[0].getName();
					getLogger().info("Protocolo_encuentra_lonja", "Lonja " + lonja.getName() + " encontrada!");
					fin = true;
				}
			} catch (FIPAException fe) {
				fe.printStackTrace();
			}
		}

		@Override
		public boolean done() {
			return fin;
		}
	};

	private class Protocolo_registro_vendedor extends SubscriptionInitiator {
		private static final long serialVersionUID = 1L;

		public Protocolo_registro_vendedor(Agent a, ACLMessage msg) {
			super(a, msg);
		}

		@Override
		protected Vector<ACLMessage> prepareSubscriptions(ACLMessage subscription) {
			Vector<ACLMessage> v = new Vector<ACLMessage>();
			subscription.addReceiver(lonja);
			subscription.setProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
			subscription.setConversationId(Tokens.SUBSCRIPCION);
			MensajeSubscripcion ms = new MensajeSubscripcion();
			ms.setRol("seller");
			try {
				subscription.setContentObject(ms);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			getLogger().info("Protocolo_registro_vendedor",
					myAgent.getLocalName() + " ha solicitado registrarse en la lonja " + lonja.getName());
			v.add(subscription);
			return v;
		}

		@Override
		protected void handleAgree(ACLMessage agree) {
			getLogger().info("Registrar_vendedor", myAgent.getLocalName() + " registrado!");
		}

		@Override
		protected void handleRefuse(ACLMessage refuse) {
			getLogger().info("Registrar_vendedor", myAgent.getLocalName() + " no se ha podido registrar correctamente");
		}

	}

	private class Protocolo_deposito extends TickerBehaviour {

		public Protocolo_deposito(Agent a, long period) {
			super(a, period);
		}

		private static final long serialVersionUID = 1L;

		public void onTick() {
			ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
			request.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
			request.setPerformative(ACLMessage.REQUEST);
			request.addReceiver(lonja);
			request.setConversationId(Tokens.LOTES);
			MensajeLotes ml = new MensajeLotes();
			ml.setLotes(lotes);
			try {
				request.setContentObject(ml);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			myAgent.send(request);
			getLogger().info("Protocolo_deposito", "Lotes enviados");
			// Analizar respuesta, eliminar lotes locales
			// Recargar lotes?
		}
	}
}
