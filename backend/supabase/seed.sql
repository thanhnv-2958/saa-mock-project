-- Seed content for the Home and Awards screens: the SAA 2025 event (F003), its 6 award categories with quantity
-- and unit, and their prize value rows (F004). `supabase db reset` runs this after supabase/migrations/ (tables,
-- RLS, grants), as the table owner, not through the API. Content changes only through this file or a migration,
-- never from the app.
--
-- VN text is verbatim from the Figma design (MoMorph file 9ypp4enmFmdK3YAFJLIu6C): venue and
-- livestream note from [iOS] Home OuH1BUTYT0; award names, long descriptions, quantities, units, amounts and notes
-- from plans/261202-1026-home-screen/momorph/award-texts-from-figma.md. Only edge spaces were trimmed and double
-- spaces collapsed. Descriptions carry "\n" (line break) and "\n\n" (blank line) where each award's Figma render
-- breaks (FR-006): only Signature 2025 - Creator and MVP break; Top Talent follows the web render.
-- Award names are English brand names, kept as-is in EN and JA.
-- EN/JA text (descriptions, units, notes) is an agent draft: grep "pending native review" for every row awaiting
-- review. The award and prize content must stay identical to migration 20261203071125_add_award_quantity_and_prizes.sql,
-- which backfills databases seeded before that change.

insert into public.event
  (start_time, venue_vn, venue_en, venue_ja, livestream_note_vn, livestream_note_en, livestream_note_ja)
values
  -- SAA 2025 · EN/JA draft: pending native review
  ('2026-12-26 00:00:00+07',
   'Âu Cơ Art Center',
   'Au Co Art Center',
   'アウコー・アートセンター',
   'Tường thuật trực tiếp tại Group Facebook Sun* Family',
   'Live coverage in the Sun* Family Facebook group',
   'Facebookグループ「Sun* Family」でライブ配信');

insert into public.awards
  (sort_order, image_key, name_vn, name_en, name_ja, description_vn, description_en, description_ja,
   quantity, quantity_unit_vn, quantity_unit_en, quantity_unit_ja)
values
  -- 1 · Top Talent · EN/JA draft: pending native review
  (1, 'top_talent',
   'Top Talent', 'Top Talent', 'Top Talent',
   'Giải thưởng Top Talent vinh danh những cá nhân xuất sắc toàn diện – những người không ngừng khẳng định năng lực chuyên môn vững vàng, hiệu suất công việc vượt trội, luôn mang lại giá trị vượt kỳ vọng, được đánh giá cao bởi khách hàng và đồng đội. Với tinh thần sẵn sàng nhận mọi nhiệm vụ tổ chức giao phó, họ luôn là nguồn cảm hứng, thúc đẩy động lực và tạo ảnh hưởng tích cực đến cả tập thể.',
   'The Top Talent award honors well-rounded, outstanding individuals – people who consistently prove their solid professional expertise and exceptional work performance, always deliver value beyond expectations, and are highly regarded by clients and teammates. Ready to take on any mission the organization entrusts to them, they are a constant source of inspiration, driving motivation and creating a positive influence on the whole team.',
   'Top Talent賞は、総合的に卓越した個人を称える賞です。確かな専門性と際立った業務成果を示し続け、常に期待を超える価値を生み出し、顧客やチームメンバーから高く評価されている人たちです。組織から託されたあらゆる任務を引き受ける姿勢を持ち、常にインスピレーションの源として、チーム全体の意欲を高め、前向きな影響を与えています。',
   10, 'Cá nhân', 'Individuals', '個人'),
  -- 2 · Top Project · EN/JA draft: pending native review
  (2, 'top_project',
   'Top Project', 'Top Project', 'Top Project',
   'Giải thưởng Top Project vinh danh các tập thể dự án xuất sắc với kết quả kinh doanh vượt kỳ vọng, hiệu quả vận hành tối ưu và tinh thần làm việc tận tâm. Đây là các dự án có độ phức tạp kỹ thuật cao, hiệu quả tối ưu hóa nguồn lực và chi phí tốt, đề xuất các ý tưởng có giá trị cho khách hàng, đem lại lợi nhuận vượt trội và nhận được phản hồi tích cực từ khách hàng. Các thành viên tuân thủ nghiêm ngặt các tiêu chuẩn phát triển nội bộ trong phát triển dự án, tạo nên một hình mẫu về sự xuất sắc và chuyên nghiệp.',
   'The Top Project award honors outstanding project teams with business results beyond expectations, optimal operational efficiency and a dedicated work ethic. These are projects of high technical complexity that optimize resources and costs well, propose valuable ideas to clients, deliver exceptional profit and earn positive feedback from clients. Their members strictly follow internal development standards throughout the project, setting an example of excellence and professionalism.',
   'Top Project賞は、期待を超えるビジネス成果、最適な運用効率、そして献身的な仕事ぶりを示した優れたプロジェクトチームを称える賞です。技術的難易度が高く、リソースとコストを効果的に最適化し、顧客に価値あるアイデアを提案し、卓越した利益をもたらし、顧客から高い評価を得たプロジェクトが対象です。メンバーはプロジェクト開発において社内の開発基準を厳格に守り、卓越性とプロフェッショナリズムの模範となっています。',
   2, 'Tập thể', 'Teams', '団体'),
  -- 3 · Top Project Leader · EN/JA draft: pending native review
  (3, 'top_project_leader',
   'Top Project Leader', 'Top Project Leader', 'Top Project Leader',
   'Giải thưởng Top Project Leader vinh danh những nhà quản lý dự án xuất sắc – những người hội tụ năng lực quản lý vững vàng, khả năng truyền cảm hứng mạnh mẽ, và tư duy “Aim High – Be Agile” trong mọi bài toán và bối cảnh. Dưới sự dẫn dắt của họ, các thành viên không chỉ cùng nhau vượt qua thử thách và đạt được mục tiêu đề ra, mà còn giữ vững ngọn lửa nhiệt huyết, tinh thần Wasshoi, và trưởng thành để trở thành phiên bản tinh hoa – hạnh phúc hơn của chính mình.',
   'The Top Project Leader award honors outstanding project managers – people who combine solid management skills, a strong ability to inspire, and an “Aim High – Be Agile” mindset in every problem and context. Under their leadership, team members not only overcome challenges together and reach their goals, but also keep their passion and Wasshoi spirit alive, and grow into the finest – and happier – versions of themselves.',
   'Top Project Leader賞は、優れたプロジェクトマネージャーを称える賞です。確かなマネジメント力、人を鼓舞する力、そしてあらゆる課題や状況において「Aim High – Be Agile」の考え方を兼ね備えた人たちです。そのリーダーシップのもとで、メンバーは共に困難を乗り越えて目標を達成するだけでなく、情熱とWasshoiの精神を持ち続け、より洗練され、より幸せな自分へと成長していきます。',
   3, 'Cá nhân', 'Individuals', '個人'),
  -- 4 · Best Manager · EN/JA draft: pending native review
  (4, 'best_manager',
   'Best Manager', 'Best Manager', 'Best Manager',
   'Giải thưởng Best Manager vinh danh những nhà lãnh đạo tiêu biểu – người đã dẫn dắt đội ngũ của mình tạo ra kết quả vượt kỳ vọng, tác động nổi bật đến hiệu quả kinh doanh và sự phát triển bền vững của tổ chức. Dưới sự lãnh đạo của họ, đội ngũ luôn chinh phục và làm chủ mọi mục tiêu bằng năng lực đa nhiệm, khả năng phối hợp hiệu quả, và tư duy ứng dụng công nghệ linh hoạt trong kỷ nguyên số. Họ truyền cảm hứng để tập thể trở nên tự tin tràn đầy năng lượng, sẵn sàng đón nhận, thậm chí dẫn dắt tạo ra những thay đổi có tính cách mạng.',
   'The Best Manager award honors exemplary leaders – those who have led their teams to results beyond expectations, with a remarkable impact on the business performance and sustainable growth of the organization. Under their leadership, the team conquers and masters every goal through versatility, effective collaboration and a flexible, technology-driven mindset in the digital age. They inspire the team to become confident and full of energy, ready to embrace – and even lead – revolutionary change.',
   'Best Manager賞は、模範となるリーダーを称える賞です。チームを率いて期待を超える成果を生み出し、組織の業績と持続的な成長に顕著な影響を与えた人たちです。そのリーダーシップのもとで、チームはマルチタスク力、効果的な連携、そしてデジタル時代にふさわしい柔軟なテクノロジー活用の発想によって、あらゆる目標を達成し、自分たちのものにしています。彼らはチームに自信とエネルギーを与え、革新的な変化を受け入れ、さらにはそれを自ら牽引する力を引き出しています。',
   1, 'Cá nhân', 'Individual', '個人'),
  -- 5 · Signature 2025 - Creator · EN/JA draft: pending native review
  (5, 'signature_2025_creator',
   'Signature 2025 - Creator', 'Signature 2025 - Creator', 'Signature 2025 - Creator',
   E'Giải thưởng Signature vinh danh cá nhân hoặc tập thể thể hiện tinh thần đặc trưng mà Sun* hướng tới trong từng thời kỳ.\n\nTrong năm 2025, giải thưởng Signature vinh danh Creator - cá nhân/tập thể mang tư duy chủ động và nhạy bén, luôn nhìn thấy cơ hội trong thách thức và tiên phong trong hành động. Họ là những người nhạy bén với vấn đề, nhanh chóng nhận diện và đưa ra những giải pháp thực tiễn, mang lại giá trị rõ rệt cho dự án, khách hàng hoặc tổ chức. Với tư duy kiến tạo và tinh thần “Creator” đặc trưng của Sun*, họ không chỉ phản ứng tích cực trước sự thay đổi mà còn chủ động tạo ra cải tiến, góp phần định hình chuẩn mực mới cho cách mà người Sun* tạo giá trị.',
   E'The Signature award honors an individual or team that embodies the defining spirit Sun* aims for in each period.\n\nIn 2025, the Signature award honors the Creator - an individual or team with a proactive, sharp mindset who always sees opportunity in challenge and leads the way in action. They are quick to sense problems, identify them fast and come up with practical solutions that bring clear value to the project, the client or the organization. With a constructive mindset and the distinctive “Creator” spirit of Sun*, they not only respond positively to change but also take the initiative to drive improvement, helping shape new standards for how Sun* people create value.',
   E'Signature賞は、Sun*が各時期に目指す特徴的な精神を体現した個人またはチームを称える賞です。\n\n2025年のSignature賞は「Creator」を称えます。主体的で鋭い発想を持ち、困難の中に機会を見いだし、率先して行動する個人・チームです。課題に敏感で、素早く問題を見極めて実践的な解決策を打ち出し、プロジェクト、顧客、組織に明確な価値をもたらします。創造的な発想とSun*ならではの「Creator」精神によって、変化に前向きに対応するだけでなく、自ら改善を生み出し、Sun*の人々が価値を生み出す新たな基準づくりに貢献しています。',
   1, 'Cá nhân hoặc tập thể', 'Individual or team', '個人または団体'),
  -- 6 · MVP (Most Valuable Person) · EN/JA draft: pending native review
  (6, 'mvp',
   'MVP (Most Valuable Person)', 'MVP (Most Valuable Person)', 'MVP (Most Valuable Person)',
   E'Giải thưởng MVP vinh danh cá nhân xuất sắc nhất năm – gương mặt tiêu biểu đại diện cho toàn bộ tập thể Sun*.\nHọ là người đã thể hiện năng lực vượt trội, tinh thần cống hiến bền bỉ, và tầm ảnh hưởng sâu rộng, để lại dấu ấn mạnh mẽ trong hành trình của Sun* suốt năm qua.\n\nKhông chỉ nổi bật bởi hiệu suất và kết quả công việc, họ còn là nguồn cảm hứng lan tỏa – thông qua suy nghĩ, hành động và ảnh hưởng tích cực của mình đối với tập thể.\nMVP là người hội tụ đầy đủ phẩm chất của người Sun* ưu tú, đồng thời mang trên mình trọng trách lớn lao: trở thành hình mẫu đại diện cho con người và tinh thần Sun*, góp phần dẫn dắt tập thể vươn tới những đỉnh cao mới.',
   E'The MVP award honors the most outstanding individual of the year – the face that represents the whole Sun* community.\nThey have shown exceptional ability, steadfast dedication and far-reaching influence, leaving a strong mark on Sun*''s journey over the past year.\n\nStanding out not only for their performance and results, they are also a source of inspiration that spreads – through their thinking, their actions and their positive influence on the team.\nThe MVP brings together every quality of an outstanding Sun* member and carries a great responsibility: to be the role model of Sun*''s people and spirit, helping lead the whole team to new heights.',
   E'MVP賞は、その年に最も活躍した個人、すなわちSun*全体を代表する顔となる人を称える賞です。\n卓越した能力、粘り強い献身、そして幅広い影響力を発揮し、この1年のSun*の歩みに強い足跡を残しました。\n\n業務の成果や実績で際立つだけでなく、その考え方や行動、チームへの前向きな影響を通じて、周囲にインスピレーションを広げています。\nMVPは優れたSun*メンバーとしての資質をすべて兼ね備え、Sun*の人と精神を体現する模範となり、チームをさらなる高みへ導くという大きな責任を担っています。',
   1, 'Cá nhân', 'Individual', '個人');

-- Prize value rows, matched to their award by sort_order. EN/JA draft: pending native review.
insert into public.award_prizes (award_id, sort_order, amount_vnd, note_vn, note_en, note_ja)
select a.id, v.sort_order, v.amount_vnd, v.note_vn, v.note_en, v.note_ja
  from (values
    (1, 1, 7000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (2, 1, 15000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (3, 1, 7000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (4, 1, 10000000, 'cho mỗi giải thưởng', 'per award', '1賞あたり'),
    (5, 1, 5000000, 'cho giải cá nhân', 'for the individual award', '個人賞の場合'),
    (5, 2, 8000000, 'cho giải tập thể', 'for the team award', '団体賞の場合'),
    (6, 1, 15000000, 'cho giải cá nhân', 'for the individual award', '個人賞の場合')
  ) as v (award_sort_order, sort_order, amount_vnd, note_vn, note_en, note_ja)
  join public.awards a on a.sort_order = v.award_sort_order;
