using System;
using System.Linq;
using System.Collections.Generic;
using System.Net;
using System.Net.NetworkInformation;
using System.Text.RegularExpressions;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Diagnostics;

namespace ControleDosPais {
    sealed class Rule {
        public string nome {get;set;}
        public string estado {get;set;}
        public string tipo {get;set;}
        public string @ref {get;set;}
        public bool duplicada {get;set;}
        public bool Active => estado == "ligado";
        public string DisplayName => SafeName(nome);
        public bool Writable => tipo=="internet" && !duplicada && (Active || estado=="desligado") &&
            !string.IsNullOrEmpty(@ref) && nome==DisplayName;
        internal static string SafeName(string s) {
            if(string.IsNullOrWhiteSpace(s) || Regex.IsMatch(s,@"(?:[0-9]{1,3}\.){3}[0-9]{1,3}|(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}|[a-f0-9]{12}|:.*:|cookie|senha|token|password|sessionid|://|=",RegexOptions.IgnoreCase))
                return "Nome oculto por privacidade";
            return s;
        }
    }
    sealed class Reply {
        public string tipo {get;set;}
        public int numero {get;set;}
        public Rule[] regras {get;set;}
        public bool tema {get;set;}
    }
    interface IRouterPage {
        bool IsHomeNetwork {get;}
        int Document {get;}
        Task<string> ExecuteAsync(string script);
    }
    sealed class RouterEngine {
        readonly IRouterPage page;
        readonly string reader;
        readonly JavaScriptSerializer json = new JavaScriptSerializer {MaxJsonLength=262144};
        static readonly TimeSpan ReadLimit=TimeSpan.FromSeconds(30);
        public RouterEngine(IRouterPage page,string reader){this.page=page;this.reader=reader;}
        public static bool Allowed(string value) {
            Uri u;
            return Uri.TryCreate(value,UriKind.Absolute,out u) && u.Scheme=="http" &&
                u.Host=="192.168.1.1" && u.Port==80 && u.UserInfo.Length==0;
        }
        public static bool AtHome() {
            try {
                return NetworkInterface.GetAllNetworkInterfaces().Any(n =>
                    n.OperationalStatus==OperationalStatus.Up &&
                    (n.NetworkInterfaceType==NetworkInterfaceType.Ethernet ||
                     n.NetworkInterfaceType==NetworkInterfaceType.Wireless80211 ||
                     n.NetworkInterfaceType==NetworkInterfaceType.GigabitEthernet ||
                     n.NetworkInterfaceType==NetworkInterfaceType.FastEthernetT) &&
                    n.GetIPProperties().GatewayAddresses.Any(g=>g.Address.Equals(IPAddress.Parse("192.168.1.1"))));
            } catch {return false;}
        }
        public async Task<Reply> CallAsync(int step,object edit,string pending,int theme,CancellationToken token) {
            token.ThrowIfCancellationRequested();
            if(!page.IsHomeNetwork) throw new InvalidOperationException("Conecte-se à rede de casa.");
            string raw=await page.ExecuteAsync(reader+"("+step+","+json.Serialize(edit)+","+json.Serialize(pending)+","+theme+")");
            token.ThrowIfCancellationRequested();
            return json.Deserialize<Reply>(raw) ?? new Reply{tipo="aguarde"};
        }
        public async Task<Reply> ReadAsync(bool fresh,string pending,CancellationToken token) {
            var watch=Stopwatch.StartNew();
            int step=fresh?-3:0, version=page.Document, samples=0,retries=0,login=0;
            string previous=null;
            long progress=0;
            while(watch.Elapsed<ReadLimit) {
                token.ThrowIfCancellationRequested();
                if(version!=page.Document){version=page.Document;step=0;samples=0;login=0;previous=null;progress=watch.ElapsedMilliseconds;}
                var row=await CallAsync(step,null,pending,0,token);
                if(version!=page.Document) continue;
                if(row.tipo=="login") {
                    if(++login>=3)return row;
                } else login=0;
                if(row.tipo=="passo"){step=row.numero;progress=watch.ElapsedMilliseconds;previous=null;samples=0;}
                else if(row.tipo=="lista"||row.tipo=="ambiguo") {
                    var key=json.Serialize(row);
                    samples=key==previous?samples+1:1;previous=key;
                    bool empty=row.regras!=null&&row.regras.Length==0;
                    if(samples>=(empty?12:3)){
                        if(empty&&retries<1){retries++;step=-3;progress=watch.ElapsedMilliseconds;previous=null;samples=0;}
                        else return row;
                    }
                } else {
                    previous=null;samples=0;
                    if(row.tipo=="aguarde"&&watch.ElapsedMilliseconds-progress>3500&&retries<2){
                        retries++;step=-3;progress=watch.ElapsedMilliseconds;
                    }
                }
                await Task.Delay(120,token);
            }
            return new Reply{tipo="timeout"};
        }
        public static Rule Match(Reply reply,Rule old) {
            if(reply.tipo!="lista" || reply.regras==null || !old.Writable)return null;
            var matches=reply.regras.Where(r=>r.@ref==old.@ref&&r.Writable&&r.nome==old.nome).ToList();
            return matches.Count==1?matches[0]:null;
        }
        public async Task<Tuple<Reply,bool>> ToggleAsync(Rule original,CancellationToken token) {
            if(!original.Writable) return Tuple.Create(new Reply{tipo="ambiguo"},false);
            int doc=page.Document;
            var before=await ReadAsync(true,original.@ref,token);
            var target=Match(before,original);
            if(target==null||target.estado!=original.estado||page.Document!=doc)return Tuple.Create(before,false);
            Func<string,Task<Reply>> phase=action=>CallAsync(0,new {@ref=original.@ref,esperado=original.estado,fase=action},original.@ref,0,token);
            if((await phase("abrir")).tipo!="aberto")return Tuple.Create(await ReadAsync(true,null,token),false);
            bool ready=false;
            var watch=Stopwatch.StartNew();
            while(watch.Elapsed<TimeSpan.FromSeconds(10)&&doc==page.Document){
                var p=await phase("pronto");
                if(p.tipo=="pronto"){ready=true;break;}
                if(p.tipo!="aguarde")break;
                await Task.Delay(120,token);
            }
            if(!ready||doc!=page.Document)return Tuple.Create(await ReadAsync(true,null,token),false);
            // Único envio permitido. Qualquer resposta ambígua dá lugar a uma leitura, nunca a outro Aplicar.
            Reply result;
            bool sent=false;
            try {sent=(await phase("aplicar")).tipo=="enviado";}
            catch(OperationCanceledException){throw;}
            catch { /* Não sabemos se alcançou o roteador; não reenviar. */ }
            await Task.Delay(350,token);
            for(int i=0;i<3;i++){
                result=await ReadAsync(true,original.@ref,token);
                var after=Match(result,original);
                if(sent&&after!=null&&doc==page.Document&&after.estado==(original.Active?"desligado":"ligado"))
                    return Tuple.Create(result,true);
                if(result.tipo!="lista"||i==2||!sent||doc!=page.Document) return Tuple.Create(result,false);
            }
            return Tuple.Create(new Reply{tipo="timeout"},false);
        }
    }
}
