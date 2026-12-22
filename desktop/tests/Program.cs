using System;
using System.Collections.Generic;
using System.Threading;
using System.Threading.Tasks;
using ControleDosPais;
namespace Tests {
    class Fake : IRouterPage {
        public bool IsHomeNetwork {get;set;}=true;
        public int Document {get;set;}=1;
        public int sends;
        public bool ChangeAfterSend=true, ChangeBefore=false;
        string state="desligado";
        public Task<string> ExecuteAsync(string script){
            if(script.Contains("\"fase\":\"abrir\""))return Task.FromResult("{\"tipo\":\"aberto\"}");
            if(script.Contains("\"fase\":\"pronto\""))return Task.FromResult("{\"tipo\":\"pronto\"}");
            if(script.Contains("\"fase\":\"aplicar\"")){
                sends++;if(ChangeAfterSend)state="ligado";
                return Task.FromResult("{\"tipo\":\"enviado\"}");
            }
            if(ChangeBefore)state="ligado";
            return Task.FromResult("{\"tipo\":\"lista\",\"regras\":[{\"nome\":\"Aurora\",\"estado\":\""+state+"\",\"tipo\":\"internet\",\"ref\":\"1-2-3\",\"duplicada\":false}]}");
        }
    }
    static class Program {
        static void Check(bool b,string label){if(!b)throw new Exception(label);Console.WriteLine("OK "+label);}
        static Rule Original()=>new Rule{nome="Aurora",estado="desligado",tipo="internet",@ref="1-2-3"};
        static void Main(){
            Check(RouterEngine.Allowed("http://192.168.1.1/anything")&&!RouterEngine.Allowed("http://192.168.1.1.evil.example/")&&!RouterEngine.Allowed("https://192.168.1.1/")&&!RouterEngine.Allowed("http://192.168.1.1:81/"),"origem local exata");
            var fake=new Fake();
            var engine=new RouterEngine(fake,"reader");
            var outcome=engine.ToggleAsync(Original(),CancellationToken.None).GetAwaiter().GetResult();
            Check(outcome.Item2&&fake.sends==1,"um único envio e confirmação");
            fake=new Fake{ChangeAfterSend=false};
            engine=new RouterEngine(fake,"reader");
            outcome=engine.ToggleAsync(Original(),CancellationToken.None).GetAwaiter().GetResult();
            Check(!outcome.Item2&&fake.sends==1,"estado não confirmado nunca reenvia a gravação");
            fake=new Fake{ChangeBefore=true};
            engine=new RouterEngine(fake,"reader");
            outcome=engine.ToggleAsync(Original(),CancellationToken.None).GetAwaiter().GetResult();
            Check(!outcome.Item2&&fake.sends==0,"mudança concorrente impede envio");
            var rule=Original();rule.duplicada=true;
            Check(!rule.Writable&&Rule.SafeName("192.0.2.1")=="Nome oculto por privacidade","regra ambígua ou nome sensível");
            fake=new Fake{IsHomeNetwork=false};engine=new RouterEngine(fake,"reader");
            try{engine.ReadAsync(false,null,CancellationToken.None).GetAwaiter().GetResult();throw new Exception("rede indevida");}
            catch(InvalidOperationException){Check(fake.sends==0,"sem leitura fora da rede");}
        }
    }
}
