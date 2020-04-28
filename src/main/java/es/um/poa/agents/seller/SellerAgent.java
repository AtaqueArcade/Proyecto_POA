package es.um.poa.agents.seller;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import jade.core.behaviours.SimpleBehaviour;

import org.yaml.snakeyaml.Yaml;

import es.um.poa.agents.POAAgent;

public class SellerAgent extends POAAgent {

	private static final long serialVersionUID = 1L;

	public void setup() {
		super.setup();

		Object[] args = getArguments();
		if (args != null && args.length == 1) {
			String configFile = (String) args[0];
			SellerAgentConfig config = initAgentFromConfigFile(configFile);

			if (config != null) {

			} else {
				doDelete();
			}
			addBehaviour(new ProtocoloBusqueda());
		} else {
			getLogger().info("ERROR", "Requiere fichero de cofiguración.");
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

	private class ProtocoloBusqueda extends SimpleBehaviour {
		private static final long serialVersionUID = 1L;
		private boolean match = false;

		@Override
		public void action() {
		}

		@Override
		public boolean done() {
			return match;
		}

	}
}
