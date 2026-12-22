using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Linq;
using System.Net;
using System.Reflection;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace ControleDosPais {
    sealed class MainForm : Form, IRouterPage {
        static readonly Color BG=Color.FromArgb(8,15,25), PanelColor=Color.FromArgb(21,31,44),
            Ink=Color.FromArgb(237,248,255), Muted=Color.FromArgb(174,190,209), Cyan=Color.FromArgb(109,233,235);
        const string Home="http://192.168.1.1/";
        const string Repo="https://github.com/dev-edson2020/Controle-dos-Pais/releases";
        readonly Panel host=new Panel();
        readonly FlowLayoutPanel list=new FlowLayoutPanel();
        readonly Label status=new Label();
        readonly Button refresh=new Button(), logout=new Button(), original=new Button(), update=new Button();
        readonly System.Windows.Forms.Timer timer=new System.Windows.Forms.Timer();
        readonly CancellationTokenSource lifetime=new CancellationTokenSource();
        WebView2 web;
        TableLayoutPanel layout;
        string desktopLogin;
        RouterEngine engine;
        bool busy, authentic, login, originalLogin, lastNetwork, loaded, navigation, initialized;
        int document;
        string profile;
        DateTime lastAttempt=DateTime.MinValue, lastResume=DateTime.MinValue;
        public bool IsHomeNetwork => RouterEngine.AtHome();
        public int Document => document;

        public MainForm() {
            Text="Controle dos Pais";
            Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);
            StartPosition=FormStartPosition.CenterScreen; ClientSize=new Size(550,650);
            MinimumSize=new Size(430,490);
            BackColor=BG; ForeColor=Ink; Font=new Font("Segoe UI",10);
            var root=layout=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=5,Padding=new Padding(16),BackColor=BG};
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));
            root.RowStyles.Add(new RowStyle(SizeType.Absolute,64));
            root.RowStyles.Add(new RowStyle(SizeType.Absolute,44));
            root.RowStyles.Add(new RowStyle(SizeType.Absolute,40));
            root.RowStyles.Add(new RowStyle(SizeType.Percent,100));
            root.RowStyles.Add(new RowStyle(SizeType.Absolute,51));
            var head=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=3,RowCount=2,Margin=Padding.Empty};
            head.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,48));
            head.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));
            head.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,78));
            head.RowStyles.Add(new RowStyle(SizeType.Percent,62));
            head.RowStyles.Add(new RowStyle(SizeType.Percent,38));
            var icon=new PictureBox{Image=Icon.ToBitmap(),SizeMode=PictureBoxSizeMode.CenterImage,Dock=DockStyle.Fill};
            head.Controls.Add(icon,0,0);head.SetRowSpan(icon,2);
            head.Controls.Add(Label("Controle dos Pais",17,Ink,true),1,0);
            head.Controls.Add(Label("ZTE F670L  •  Rede de casa",9,Muted),1,1);
            StyleButton(logout,"Sair",false); logout.Click+=async(_,__)=>await SignOut();
            head.Controls.Add(logout,2,0);head.SetRowSpan(logout,2);
            root.Controls.Add(head,0,0);
            StyleButton(refresh,"Atualizar",true);refresh.Click+=async(_,__)=>await RefreshRules(true);
            var bar=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=2,Margin=Padding.Empty};
            bar.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));bar.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,108));
            status.Dock=DockStyle.Fill;status.ForeColor=Muted;status.TextAlign=ContentAlignment.MiddleLeft;
            status.Text="Preparando…";bar.Controls.Add(status,0,0);bar.Controls.Add(refresh,1,0);root.Controls.Add(bar,0,1);
            StyleButton(update,"Versões para Windows",false);
            update.Click+=(_,__)=>Process.Start(new ProcessStartInfo(Repo){UseShellExecute=true});
            root.Controls.Add(update,0,2);
            host.Dock=DockStyle.Fill;host.BackColor=BG;root.Controls.Add(host,0,3);
            list.Dock=DockStyle.Fill;list.AutoScroll=true;list.WrapContents=false;list.FlowDirection=FlowDirection.TopDown;
            list.BackColor=BG;list.Padding=new Padding(0,8,0,8);host.Controls.Add(list);
            list.SizeChanged+=(_,__)=>ResizeRows();
            var foot=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=2,RowCount=2,Margin=Padding.Empty};
            foot.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));foot.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));
            foot.RowStyles.Add(new RowStyle(SizeType.Percent,55));foot.RowStyles.Add(new RowStyle(SizeType.Percent,45));
            StyleButton(original,"Formulário original",false);
            original.Click+=async(_,__)=>{
                if(!login||busy||engine==null)return;
                originalLogin=!originalLogin;
                original.Text=originalLogin?"Visual do app":"Formulário original";
                try {
                    if(originalLogin) await PaintDesktopLogin(false);
                    await engine.CallAsync(0,null,null,originalLogin?-1:1,lifetime.Token);
                    if(!originalLogin) await PaintDesktopLogin(true);
                }catch{}
            };
            original.Visible=false;foot.Controls.Add(original,0,0);
            var version=Label("v0.1.1 • Windows",9,Muted);version.TextAlign=ContentAlignment.MiddleRight;foot.Controls.Add(version,1,0);
            var credit=Label("© Desenvolvido por Edson Meira",9,Muted);credit.TextAlign=ContentAlignment.MiddleCenter;
            foot.Controls.Add(credit,0,1);foot.SetColumnSpan(credit,2);root.Controls.Add(foot,0,4);
            Controls.Add(root);
            timer.Interval=1600;
            timer.Tick+=async(_,__)=>await TickAsync();
            Shown+=async(_,__)=>{await InitializeAsync(); _=CheckUpdateAsync();};
            Activated+=async(_,__)=>{
                if(!initialized||busy||login||!authentic||DateTime.UtcNow-lastResume<TimeSpan.FromSeconds(3))return;
                lastResume=DateTime.UtcNow;await RefreshRules(true);
            };
            FormClosing+=(_,__)=>{lifetime.Cancel();timer.Stop();};
        }

        static Label Label(string value,float size,Color color,bool bold=false) =>
            new Label{Text=value,Font=new Font("Segoe UI",size,bold?FontStyle.Bold:FontStyle.Regular),
                ForeColor=color,BackColor=Color.Transparent,Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft,
                AutoEllipsis=true,Margin=Padding.Empty};
        static void StyleButton(Button b,string text,bool primary){
            b.Text=text;b.Dock=DockStyle.Fill;b.Margin=new Padding(3);
            b.FlatStyle=FlatStyle.Flat;b.FlatAppearance.BorderSize=0;b.BackColor=primary?Color.FromArgb(16,43,55):BG;
            b.ForeColor=primary?Cyan:Muted;b.Cursor=Cursors.Hand;b.Font=new Font("Segoe UI",9);
        }

        async Task InitializeAsync(){
            busy=true;
            try{
                profile=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                    "ControleDosPais","WebView");
                Directory.CreateDirectory(profile);
                web=new WebView2{Dock=DockStyle.Fill,DefaultBackgroundColor=BG,
                    CreationProperties=new CoreWebView2CreationProperties{UserDataFolder=profile,IsInPrivateModeEnabled=true}};
                host.Controls.Add(web);
                list.BringToFront();
                await web.EnsureCoreWebView2Async();
                var core=web.CoreWebView2;
                var settings=core.Settings;
                settings.AreDevToolsEnabled=false;
                settings.AreDefaultContextMenusEnabled=false;
                settings.IsWebMessageEnabled=false;
                settings.AreHostObjectsAllowed=false;
                settings.IsPasswordAutosaveEnabled=false;
                settings.IsGeneralAutofillEnabled=false;
                core.NewWindowRequested+=(_,e)=>e.Handled=true;
                core.PermissionRequested+=(_,e)=>e.State=CoreWebView2PermissionState.Deny;
                core.DownloadStarting+=(_,e)=>{e.Cancel=true;e.Handled=true;};
                core.AddWebResourceRequestedFilter("*",CoreWebView2WebResourceContext.All);
                core.WebResourceRequested+=(_,e)=>{
                    if(!IsHomeNetwork||!RouterEngine.Allowed(e.Request.Uri))
                        e.Response=core.Environment.CreateWebResourceResponse(new MemoryStream(),403,"Blocked","Content-Type: text/plain");
                };
                core.NavigationStarting+=(_,e)=>{
                    if(!IsHomeNetwork||!RouterEngine.Allowed(e.Uri)){e.Cancel=true;return;}
                    navigation=true;document++;
                };
                core.FrameNavigationStarting+=(_,e)=>{if(!IsHomeNetwork||!RouterEngine.Allowed(e.Uri))e.Cancel=true;};
                core.NavigationCompleted+=(_,e)=>{navigation=false;if(!e.IsSuccess)loaded=false;};
                using(var stream=Assembly.GetExecutingAssembly().GetManifestResourceStream("ControleDosPais.painel.js"))
                using(var reader=new StreamReader(stream))engine=new RouterEngine(this,reader.ReadToEnd());
                using(var stream=Assembly.GetExecutingAssembly().GetManifestResourceStream("ControleDosPais.desktop-login.js"))
                using(var reader=new StreamReader(stream)) desktopLogin=reader.ReadToEnd();
                initialized=true;
                lastNetwork=IsHomeNetwork;
            }catch{
                status.Text="WebView2 indisponível. Instale o runtime oficial da Microsoft.";
                refresh.Text="Tentar novamente";refresh.Visible=true;
                if(web!=null){host.Controls.Remove(web);web.Dispose();web=null;}
                busy=false;return;
            }
            busy=false;timer.Start();
            await RefreshRules(false);
        }

        public async Task<string> ExecuteAsync(string script) {
            if(web==null || web.CoreWebView2==null || navigation ||
                !RouterEngine.Allowed(web.CoreWebView2.Source ?? ""))return "{\"tipo\":\"aguarde\"}";
            var task=web.CoreWebView2.ExecuteScriptAsync(script);
            if(await Task.WhenAny(task,Task.Delay(5000,lifetime.Token))!=task)
                return "{\"tipo\":\"aguarde\"}";
            return await task;
        }

        async Task TickAsync(){
            if(IsDisposed||!initialized||busy)return;
            bool net=IsHomeNetwork;
            if(!net) {
                if(lastNetwork||status.Text.StartsWith("Preparando")){
                    status.Text="Sem rede de casa • último estado";list.Enabled=false;login=false;list.BringToFront();original.Visible=false;LoginLayout(false);
                } lastNetwork=false;return;
            }
            if(!lastNetwork){lastNetwork=true;await RefreshRules(true);return;}
            if(login) await RefreshRules(false);
            else if(!authentic&&DateTime.UtcNow-lastAttempt>TimeSpan.FromSeconds(10)) await RefreshRules(false);
        }

        void Begin(string title){
            busy=true;refresh.Enabled=false;logout.Enabled=false;list.Enabled=false;status.Text=title;
        }
        void End(){
            busy=false;refresh.Enabled=true;logout.Enabled=true;list.Enabled=authentic&&!login&&IsHomeNetwork;
        }
        async Task RefreshRules(bool fresh) {
            if(busy||IsDisposed)return;
            if(!initialized){await InitializeAsync();return;}
            if(!IsHomeNetwork){status.Text="Conecte-se à rede de casa.";list.Enabled=false;list.BringToFront();return;}
            lastAttempt=DateTime.UtcNow;
            bool wasLogin=login;
            Begin(wasLogin?"Entrar no roteador":"Atualizando regras…");
            try {
                if(!loaded) {
                    web.CoreWebView2.Navigate(Home);
                    loaded=true;
                    fresh=false;
                }
                var r=await engine.ReadAsync(fresh&&!wasLogin,null,lifetime.Token);
                await RenderAsync(r,wasLogin);
            }catch(OperationCanceledException){}
            catch {status.Text="Não foi possível consultar. Clique em Atualizar.";list.BringToFront();authentic=false;login=false;}
            finally {End();}
        }
        async Task PaintDesktopLogin(bool enabled) {
            if(string.IsNullOrEmpty(desktopLogin))return;
            await ExecuteAsync(desktopLogin+"("+(enabled?"true":"false")+")");
            // O centrador do leitor recalcula a posição do botão após o ajuste de layout.
            if(enabled) await engine.CallAsync(0,null,null,0,lifetime.Token);
        }

        void LoginLayout(bool show) {
            layout.RowStyles[2].Height=show?0:40;
            update.Visible=!show;
        }

        async Task RenderAsync(Reply r,bool wasLogin=false) {
            if(IsDisposed||lifetime.IsCancellationRequested)return;
            if(r.tipo=="login"){
                authentic=false;login=true;list.Controls.Clear();original.Visible=true;
                LoginLayout(true);
                status.Text="Entre com o login original do ZTE.";
                if(!originalLogin){
                    try {
                        if(!r.tema) await engine.CallAsync(0,null,null,1,lifetime.Token);
                        await PaintDesktopLogin(true);
                    }catch{}
                }
                web.BringToFront(); return;
            }
            if(wasLogin || login) try {await PaintDesktopLogin(false);}catch{}
            LoginLayout(false);
            login=false;original.Visible=false;list.BringToFront();
            if(r.tipo!="lista"||r.regras==null){
                authentic=false;
                status.Text=r.tipo=="ambiguo"?"Identificação ambígua. Atualize a lista.":"Leitura incompleta. Clique em Atualizar.";
                if(r.tipo=="timeout")loaded=false;
                return;
            }
            authentic=true;
            list.SuspendLayout();
            foreach(Control old in list.Controls.Cast<Control>().ToArray())old.Dispose();
            list.Controls.Clear();
            foreach(Rule rule in r.regras)list.Controls.Add(CreateRow(rule));
            if(r.regras.Length>0){
                var note=Label("O bloqueio segue os horários configurados no roteador.",9,Muted);note.Height=36;note.Dock=DockStyle.None;
                list.Controls.Add(note);
            }
            list.ResumeLayout();ResizeRows();status.Text=r.regras.Length==0?"Nenhuma regra cadastrada":
                r.regras.Length+(r.regras.Length==1?" regra":" regras");
        }
        void ResizeRows(){
            foreach(Control row in list.Controls)row.Width=Math.Max(100,list.ClientSize.Width-SystemInformation.VerticalScrollBarWidth-3);
        }
        Control CreateRow(Rule rule){
            var row=new TableLayoutPanel{Height=82,ColumnCount=3,RowCount=1,BackColor=PanelColor,Padding=new Padding(12),
                Margin=new Padding(0,0,0,10)};
            row.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,42));
            row.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));row.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,84));
            row.Controls.Add(new DeviceIcon{Dock=DockStyle.Fill,Kind=rule.DisplayName},0,0);
            var details=new TableLayoutPanel{Dock=DockStyle.Fill,RowCount=2,ColumnCount=1,Margin=Padding.Empty};
            details.RowStyles.Add(new RowStyle(SizeType.Percent,52));details.RowStyles.Add(new RowStyle(SizeType.Percent,48));
            details.Controls.Add(Label(rule.DisplayName,12,Ink,true),0,0);
            var color=rule.estado=="incerto"?Muted:rule.Active?Toggle.Red:Toggle.Green;
            string state=rule.estado=="incerto"?"Estado incerto":rule.Active?"Regra ativa":"Regra inativa";
            if(!rule.Writable)state+=" • somente leitura";
            details.Controls.Add(Label(state,9,color),0,1);row.Controls.Add(details,1,0);
            var toggle=new Toggle{On=rule.Active,Enabled=rule.Writable,Dock=DockStyle.Fill,TabStop=rule.Writable,
                AccessibleName=rule.DisplayName+": "+state};
            toggle.Click+=async(_,__)=>await ToggleRule(rule);
            row.Controls.Add(toggle,2,0);return row;
        }
        async Task ToggleRule(Rule rule) {
            if(busy||login||!authentic||!IsHomeNetwork||!rule.Writable)return;
            Begin("Conferindo regra…");
            try{
                var result=await engine.ToggleAsync(rule,lifetime.Token);
                await RenderAsync(result.Item1);
                if(!login) status.Text=result.Item2?"Gravado ✓":"Alteração não confirmada. Confira a lista.";
            }catch(OperationCanceledException){}
            catch{authentic=false;status.Text="Alteração incerta. Atualize para conferir.";list.BringToFront();}
            finally{End();}
        }
        async Task SignOut(){
            if(busy||web==null)return;
            Begin("Encerrando sessão…");
            authentic=false;login=false;originalLogin=false;original.Visible=false;LoginLayout(false);
            list.Controls.Clear(); list.BringToFront();
            try{
                web.CoreWebView2.CookieManager.DeleteAllCookies();
                await web.CoreWebView2.Profile.ClearBrowsingDataAsync();
            }catch{}
            loaded=false;End();await RefreshRules(false);
        }
        async Task CheckUpdateAsync(){
            try{
                using(var client=new WebClient()){
                    client.Headers[HttpRequestHeader.UserAgent]="ControleDosPaisDesktop";
                    string body=await client.DownloadStringTaskAsync("https://api.github.com/repos/dev-edson2020/Controle-dos-Pais/releases?per_page=30");
                    var json=new JavaScriptSerializer{MaxJsonLength=524288};
                    var entries=json.Deserialize<List<Dictionary<string,object>>>(body);
                    Version best=new Version(0,1,1);
                    foreach(var r in entries){
                        if(!r.ContainsKey("draft")||!(r["draft"] is bool)|| (bool)r["draft"])continue;
                        var tag=r.ContainsKey("tag_name")?r["tag_name"] as string:null;
                        if(tag==null||!tag.StartsWith("desktop-v"))continue;
                        Version n;
                        if(Version.TryParse(tag.Substring(9),out n)&&n>best)best=n;
                    }
                    if(!IsDisposed&&best>new Version(0,1,1))update.Text="Nova versão Windows: "+best;
                }
            }catch{}
        }
    }
    sealed class Toggle : Control {
        internal static readonly Color Red=Color.FromArgb(255,100,125),Green=Color.FromArgb(54,239,182);
        public bool On;
        protected override void OnPaint(PaintEventArgs e) {
            var g=e.Graphics;g.SmoothingMode=SmoothingMode.AntiAlias;
            var c=Enabled?(On?Red:Green):Color.FromArgb(124,141,151);
            var fill=Enabled?(On?Color.FromArgb(58,21,39):Color.FromArgb(16,51,44)):Color.FromArgb(25,37,43);
            float x=(Width-72)/2f,y=(Height-36)/2f;
            using(var path=new GraphicsPath()){
                path.AddArc(x,y,36,36,90,180);path.AddArc(x+36,y,36,36,270,180);path.CloseFigure();
                using(var b=new SolidBrush(fill))g.FillPath(b,path);using(var p=new Pen(c,1.5f))g.DrawPath(p,path);
            }
            using(var b=new SolidBrush(c))g.FillEllipse(b,x+(On?40:4),y+4,28,28);
            float lockX=x+(On?54:18);
            using(var p=new Pen(Color.FromArgb(9,18,26),1.8f)){
                g.DrawRectangle(p,lockX-5,y+16,10,8);
                if(On)g.DrawArc(p,lockX-4,y+10,8,12,180,180);
                else g.DrawArc(p,lockX-4,y+8,8,12,180,150);
            }
            if(Focused)ControlPaint.DrawFocusRectangle(g,ClientRectangle);
        }
        protected override void OnKeyDown(KeyEventArgs e){base.OnKeyDown(e);if(Enabled&&(e.KeyCode==Keys.Space||e.KeyCode==Keys.Enter)){OnClick(EventArgs.Empty);e.Handled=true;}}
    }
    sealed class DeviceIcon : Control {
        public string Kind;
        protected override void OnPaint(PaintEventArgs e){
            e.Graphics.SmoothingMode=SmoothingMode.AntiAlias;
            using(var p=new Pen(Color.FromArgb(184,217,232),2)){
                float x=Width/2f,y=Height/2f;
                if((Kind??"").ToLowerInvariant().Contains("pc") || (Kind??"").ToLowerInvariant().Contains("notebook")){
                    e.Graphics.DrawRectangle(p,x-13,y-10,26,17);e.Graphics.DrawLine(p,x-14,y+10,x+14,y+10);
                }else{
                    e.Graphics.DrawRectangle(p,x-7,y-13,14,26);e.Graphics.DrawLine(p,x-3,y+8,x+3,y+8);
                }
            }
        }
    }
}
